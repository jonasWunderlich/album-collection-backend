package com.hss.year;

import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.ws.rs.BadRequestException;
import jakarta.ws.rs.NotFoundException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

class YearServiceTest {

    @TempDir
    Path tempDir;

    private YearService load(String json) throws IOException {
        Path file = tempDir.resolve("year.json");
        Files.writeString(file, json);
        return new YearService(new ObjectMapper(), Optional.of(file.toString()));
    }

    private static final String ENTRIES = """
            [
              { "year": 2026, "totals": { "albums": 12 }, "artists": [ { "name": "Can", "albums": 2, "lift": 3.1 } ] },
              { "year": "1999", "totals": { "albums": 340 } }
            ]
            """;

    @Test
    void findsYearByNumberOrString() throws IOException {
        YearService service = load(ENTRIES);

        assertEquals(2, service.size());
        var first = service.findYear("2026").orElseThrow();
        assertEquals(12, first.get("totals").get("albums").asInt());
        assertEquals("Can", first.get("artists").get(0).get("name").asText());
        assertFalse(first.get("artists").get(0).has("lift"));
        assertEquals(340, service.findYear(" 1999 ").orElseThrow().get("totals").get("albums").asInt());
        assertTrue(service.findYear("1950").isEmpty());
    }

    @Test
    void resourceReturns400And404() throws IOException {
        YearResource resource = new YearResource();
        resource.yearService = load(ENTRIES);

        assertEquals(2026, resource.getYear("2026").get("year").asInt());
        assertThrows(BadRequestException.class, () -> resource.getYear(null));
        assertThrows(BadRequestException.class, () -> resource.getYear(" "));
        assertThrows(NotFoundException.class, () -> resource.getYear("1950"));
    }
}
