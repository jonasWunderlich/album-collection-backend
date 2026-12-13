package com.hss.lookup;

import io.quarkus.test.junit.QuarkusTest;
import io.restassured.config.DecoderConfig;
import io.restassured.config.RestAssuredConfig;
import org.junit.jupiter.api.Test;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.is;
import static org.hamcrest.Matchers.notNullValue;
import static org.hamcrest.Matchers.nullValue;

/** GET /world: ETag, 304 and the gzip-compressed copy. */
@QuarkusTest
class WorldEndpointTest {

    private static final RestAssuredConfig NO_DECODING =
            RestAssuredConfig.config().decoderConfig(DecoderConfig.decoderConfig().noContentDecoders());

    @Test
    void etagAndNotModified() {
        String etag = given().when().get("/world").then().statusCode(200)
                .header("ETag", notNullValue())
                .header("Cache-Control", org.hamcrest.Matchers.startsWith("no-cache"))
                .extract().header("ETag");
        given().header("If-None-Match", etag).when().get("/world").then().statusCode(304);
        given().header("If-None-Match", "W/" + etag).when().get("/world").then().statusCode(304);
        given().header("If-None-Match", "\"other\"").when().get("/world").then().statusCode(200);
    }

    @Test
    void gzipOnlyWhenAccepted() {
        given().config(NO_DECODING).header("Accept-Encoding", "gzip").when().get("/world")
                .then().statusCode(200).header("Content-Encoding", "gzip");
        given().config(NO_DECODING).header("Accept-Encoding", "gzip;q=0").when().get("/world")
                .then().statusCode(200).header("Content-Encoding", nullValue()).body("totals.albums", is(4));
    }
}
