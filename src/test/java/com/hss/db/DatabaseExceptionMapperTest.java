package com.hss.db;

import jakarta.ws.rs.core.Response;
import org.junit.jupiter.api.Test;

import java.sql.SQLException;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DatabaseExceptionMapperTest {

    @Test
    void answers503WithText() {
        Response response = new DatabaseExceptionMapper()
                .map(new DatabaseException("Query failed: SELECT 1", new SQLException("no such table")));
        assertEquals(503, response.getStatus());
        assertTrue(response.getEntity().toString().contains("music.db"));
    }
}
