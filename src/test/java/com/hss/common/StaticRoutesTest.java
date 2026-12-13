package com.hss.common;

import io.quarkus.test.junit.QuarkusTest;
import org.junit.jupiter.api.Test;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.is;

/** Frontend from frontend.dir (test: src/test/resources/test-frontend), covers from cover.dir (test: test-covers). */
@QuarkusTest
class StaticRoutesTest {

    private static final String BROWSER = "text/html,application/xhtml+xml,application/xml;q=0.9,*/*;q=0.8";

    @Test
    void servesIndexAndFiles() {
        given().header("Accept", BROWSER).when().get("/")
                .then().statusCode(200).header("Cache-Control", "no-cache").body(containsString("test-frontend"));
        given().when().get("/assets/main.js")
                .then().statusCode(200).body(containsString("console.log"));
        given().when().get("/assets/missing.js").then().statusCode(404);
    }

    @Test
    void appRoutesGetIndexHtml() {
        given().header("Accept", BROWSER).when().get("/album/1979/germs--gi")
                .then().statusCode(200).body(containsString("test-frontend"));
    }

    @Test
    void apiIsNotAffected() {
        given().header("Accept", BROWSER).when().get("/yearsAndDecades")
                .then().statusCode(200).contentType("application/json");
        given().when().get("/albums/1979/germs--gi").then().statusCode(200).body("title", is("(GI)"));
        given().when().get("/albums/1979/nope").then().statusCode(404);
    }

    @Test
    void servesCovers() {
        given().when().get("/cover/1979/germs--gi.webp").then().statusCode(200).body(is("cover"));
        given().when().get("/cover/1979/missing.webp").then().statusCode(404);
    }
}
