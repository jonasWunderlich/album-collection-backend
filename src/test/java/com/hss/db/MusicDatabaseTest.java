package com.hss.db;

import io.quarkus.test.common.QuarkusTestResource;
import io.quarkus.test.junit.QuarkusTest;
import io.agroal.api.AgroalDataSource;
import jakarta.inject.Inject;
import org.junit.jupiter.api.Test;

import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.*;
import static org.junit.jupiter.api.Assertions.assertThrows;

/** All endpoints against the small test database from {@link TestMusicDb}. */
@QuarkusTest
@QuarkusTestResource(TestMusicDb.class)
class MusicDatabaseTest {

    @Inject
    AgroalDataSource dataSource;

    @Test
    void databaseIsReadOnly() {
        assertThrows(SQLException.class, () -> {
            try (Connection c = dataSource.getConnection(); Statement s = c.createStatement()) {
                s.execute("DELETE FROM album");
            }
        });
    }

    @Test
    void albumListHasListFieldsOnly() {
        given().when().get("/albums?size=10&sortBy=releaseYear")
                .then().statusCode(200)
                .body("totalElements", is(4))
                .body("content[0].key", is("1979/germs--gi"))
                .body("content[0].albumArtist", contains("Germs"))
                .body("content[0].releaseYear", is(1979))
                .body("content[0].rating", is(9.0f))
                .body("content[0].popularity", is(60))
                .body("content[0].favorite", is(true))
                .body("content[0].state", is("CA"))
                .body("content[0]", not(hasKey("tracks")));
    }

    @Test
    void albumFiltersStillWork() {
        given().when().get("/albums?publisher=factory").then().statusCode(200).body("totalElements", is(2));
        given().when().get("/albums?hasVideo=true").then().statusCode(200).body("totalElements", is(1));
        given().when().get("/albums?hasVideo=false").then().statusCode(200).body("totalElements", is(3));
        given().when().get("/albums?decade=1970").then().statusCode(200).body("totalElements", is(2));
        // parameters are bound into AlbumFilterParams (@BeanParam): defaults and every kind of value arrive
        given().when().get("/albums").then().statusCode(200).body("size", is(20)).body("page", is(0));
        given().when().get("/albums?sortBy=rating&sortDir=desc&size=1").then().statusCode(200)
                .body("content[0].title", is("Unknown Pleasures"));
        given().when().get("/albums?ratingMin=8.5&owned=true&albumArtist=germs").then().statusCode(200)
                .body("totalElements", is(1));
        given().when().get("/albums?lastPlayedDateTo=2025-06-01").then().statusCode(200).body("totalElements", is(0));
        given().when().get("/albums?lastPlayedDateFrom=gestern").then().statusCode(400);
    }

    @Test
    void albumDetail() {
        given().when().get("/albums/1979/germs--gi")
                .then().statusCode(200)
                .body("title", is("(GI)"))
                .body("releaseYear", is(1979))
                .body("type", is("Album"))
                .body("tracks[0].position", is("A1"))
                .body("tracks[0].credits[0].role", is("Guitar"))
                .body("credits[0].name", is("Joan Jett"))
                .body("links[0].lang", is("de"))
                .body("wikipedia[0].summary", is("Debut album"))
                .body("bandcamp.about", is("Reissue"))
                .body("bandcamp.albumId", is(3061247337L))
                .body("bandcamp", not(hasKey("trackId")))
                .body("futureColumn", is("kept"))
                .body("$", not(hasKey("discogs_release_id"))) // internal column, not delivered since contract v4
                .body("$", not(hasKey("reviews")));
        given().when().get("/albums/1979/nope").then().statusCode(404);
    }

    @Test
    void artistByNameOrDiscogsId() {
        given().when().get("/albumArtist?name=germs")
                .then().statusCode(200)
                .body("name", is("Germs"))
                .body("discogsId", is(123))
                .body("description.en", is("American punk band"))
                .body("members", contains("Darby Crash", "Pat Smear"))
                .body("city.key", is("Los Angeles, US"))
                .body("about[0].text", is("About Germs"));
        given().when().get("/albumArtist?discogsId=456").then().statusCode(200).body("description", is("English rock band"));
        given().when().get("/albumArtist?name=nobody").then().statusCode(404);
        given().when().get("/albumArtist").then().statusCode(400);
    }

    @Test
    void label() {
        given().when().get("/publisher?discogsId=7")
                .then().statusCode(200).body("name", is("Factory")).body("sublabels", contains("Factory Benelux"));
    }

    @Test
    void genreStyleCountryCity() {
        given().when().get("/genre?name=rock").then().statusCode(200)
                .body("origin.year", is("1950")).body("styles[0].name", is("Post-Punk")).body("decades.'1970s'", is(2));
        given().when().get("/style?name=Post-Punk").then().statusCode(200).body("genres[0].name", is("Rock"));
        given().when().get("/country?iso=gb").then().statusCode(200).body("code", is("UK"));
        given().when().get("/country?name=Vereinigtes Königreich").then().statusCode(200)
                .body("bounds[1][0]", is(60.8f));
        given().when().get("/city?key=Manchester, UK").then().statusCode(200)
                .body("venues[0].opened", is("1982"))
                .body("venues[0].historic", is(true))
                .body("scene.artists[0].name", is("Joy Division"))
                .body("$", not(hasKey("share"))); // not a number in the database: left empty
        given().when().get("/city?name=London").then().statusCode(200).body("share", is(0.25f));
    }

    @Test
    void yearAndDecadeAreComputed() {
        given().when().get("/year?year=1979").then().statusCode(200)
                .body("year", is(1979))
                .body("decade", is(1970))
                .body("totals.albums", is(2))
                .body("totals.share", is(0.5f))
                .body("totals.myRating", is(9.5f))
                .body("cities.key", containsInAnyOrder("Los Angeles, US", "Manchester, UK"))
                .body("highlights[0].title", is("Unknown Pleasures"))
                .body("text.de", is("Das Jahr 1979"))
                .body("textSource.model", is("claude"));
        given().when().get("/decade?decade=1970s").then().statusCode(200)
                .body("years[0].year", is(1979)).body("totals.firstYear", is(1979)).body("text.de", is("Die 1970er"));
        given().when().get("/year?year=1950").then().statusCode(404);
        given().when().get("/year?year=abc").then().statusCode(400);
    }

    @Test
    void yearsAndDecades() {
        given().when().get("/yearsAndDecades").then().statusCode(200)
                .body("releaseYears", contains("1991", "1980", "1979"))
                .body("decades", contains("1990", "1980", "1970"));
    }

    @Test
    void fieldsKeepDeclarationOrder() {
        // Jackson 3 would sort alphabetically; JacksonSettings keeps the order of the model (key comes first)
        given().when().get("/albums?size=1").then().statusCode(200)
                .body(org.hamcrest.Matchers.matchesPattern("^\\{\"content\":\\[\\{\"key\":.*"));
    }

    @Test
    void healthChecksTheDatabase() {
        given().when().get("/q/health/ready").then().statusCode(200)
                .body("status", is("UP"))
                .body("checks.find { it.name == 'music.db' }.data.exportedAt", is("2026-12-11T12:00:00"));
    }

    @Test
    void corsAllowsOnlyExistingMethods() {
        given().header("Origin", "http://localhost:4200").header("Access-Control-Request-Method", "GET")
                .when().options("/albums").then().header("Access-Control-Allow-Origin", "http://localhost:4200");
        given().header("Origin", "http://localhost:4200").header("Access-Control-Request-Method", "POST")
                .when().options("/albums").then().header("Access-Control-Allow-Methods",
                        org.hamcrest.Matchers.not(org.hamcrest.Matchers.containsString("POST")));
    }

    @Test
    void world() {
        given().when().get("/world").then().statusCode(200).body("totals.albums", is(4));
    }

    @Test
    void openApiKnowsTheModels() {
        given().when().get("/q/openapi?format=json").then().statusCode(200)
                .body("components.schemas", hasKey("AlbumDetail"))
                .body("components.schemas", hasKey("AlbumArtist"))
                .body("components.schemas", hasKey("City"))
                .body("components.schemas", hasKey("PeriodSummary"))
                .body("components.schemas", hasKey("World"));
    }
}
