package com.hss.sqlite;

import io.quarkus.test.junit.QuarkusTest;
import org.junit.jupiter.api.Test;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.matchesPattern;

@QuarkusTest
class SqliteVersionResourceTest {

    @Test
    void returnsSqliteVersion() {
        given()
                .when().get("/sqlite/version")
                .then()
                .statusCode(200)
                .body(matchesPattern("3\\.\\d+\\.\\d+"));
    }
}
