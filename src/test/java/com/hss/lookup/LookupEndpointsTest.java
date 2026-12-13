package com.hss.lookup;

import io.quarkus.test.junit.QuarkusTest;
import org.junit.jupiter.api.Test;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.is;

/**
 * Lookup rules of the detail endpoints (which parameter wins, fallbacks, 400 / 404), against the test database
 * from {@link com.hss.db.TestMusicDb}.
 */
@QuarkusTest
class LookupEndpointsTest {

    @Test
    void albumArtist() {
        given().when().get("/albumArtist?name=  GERMS ").then().statusCode(200).body("name", is("Germs"));
        given().when().get("/albumArtist?name=Germs&discogsId=456").then().statusCode(200).body("name", is("Joy Division"));
        given().when().get("/albumArtist?name=Germs&discogsId=999").then().statusCode(404);
        given().when().get("/albumArtist?name= &discogsId=").then().statusCode(400);
    }

    @Test
    void publisher() {
        given().when().get("/publisher?name=factory").then().statusCode(200).body("name", is("Factory"));
        given().when().get("/publisher?name=Nope&discogsId=7").then().statusCode(200).body("name", is("Factory"));
        given().when().get("/publisher?name=Nope").then().statusCode(404);
        given().when().get("/publisher").then().statusCode(400);
    }

    @Test
    void genreAndStyle() {
        given().when().get("/genre?key=ROCK").then().statusCode(200).body("name", is("Rock"));
        given().when().get("/genre?name=Nope&key=Rock").then().statusCode(200).body("name", is("Rock"));
        given().when().get("/genre?name=Jazz").then().statusCode(404);
        given().when().get("/genre").then().statusCode(400);
        given().when().get("/style?key=post-punk").then().statusCode(200).body("name", is("Post-Punk"));
        given().when().get("/style?name=Britpop").then().statusCode(404);
        given().when().get("/style").then().statusCode(400);
    }

    @Test
    void country() {
        given().when().get("/country?key=uk").then().statusCode(200).body("code", is("UK"));
        given().when().get("/country?name=United Kingdom").then().statusCode(200).body("code", is("UK"));
        given().when().get("/country?name=UK").then().statusCode(200).body("code", is("UK"));
        given().when().get("/country?iso=GB&key=Nope").then().statusCode(200).body("code", is("UK"));
        given().when().get("/country?iso=XX&name=UK").then().statusCode(404);
        given().when().get("/country?key=Nope&name=UK").then().statusCode(404);
        given().when().get("/country").then().statusCode(400);
    }

    @Test
    void city() {
        given().when().get("/city?name=manchester").then().statusCode(200).body("key", is("Manchester, UK"));
        given().when().get("/city?name=London, UK").then().statusCode(200).body("name", is("London")); // name tried as key
        given().when().get("/city?name=Manchester&key=London, UK").then().statusCode(200).body("name", is("London"));
        given().when().get("/city?key=Manchester").then().statusCode(404);
        given().when().get("/city").then().statusCode(400);
    }

    @Test
    void periodParameters() {
        given().when().get("/decade?decade=1980").then().statusCode(200).body("decade", is(1980));
        given().when().get("/decade?decade=1960s").then().statusCode(404);
        given().when().get("/decade").then().statusCode(400);
        given().when().get("/year").then().statusCode(400);
        given().when().get("/year?year=1980").then().statusCode(200).body("$", org.hamcrest.Matchers.not(
                org.hamcrest.Matchers.hasKey("text"))); // no AI text for 1980
    }
}
