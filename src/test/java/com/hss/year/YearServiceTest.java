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
              { "year": 2026, "albums": 12, "topArtists": [ { "name": "Can", "albums": 2 } ] },
              { "year": "1999", "albums": 340 }
            ]
            """;

    @Test
    void findsYearByNumberOrString() throws IOException {
        YearService service = load(ENTRIES);

        assertEquals(2, service.size());
        var first = service.findYear("2026").orElseThrow();
        assertEquals(12, first.get("albums").asInt());
        assertEquals("Can", first.get("topArtists").get(0).get("name").asText());
        assertEquals(340, service.findYear(" 1999 ").orElseThrow().get("albums").asInt());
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

    @Test
    void missingFileGives404() {
        YearResource resource = new YearResource();
        resource.yearService = new YearService(new ObjectMapper(), Optional.empty());

        assertThrows(NotFoundException.class, () -> resource.getYear("2026"));
    }
}
