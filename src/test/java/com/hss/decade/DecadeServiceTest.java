package com.hss.decade;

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

class DecadeServiceTest {

    @TempDir
    Path tempDir;

    private DecadeService load(String json) throws IOException {
        Path file = tempDir.resolve("decade.json");
        Files.writeString(file, json);
        return new DecadeService(new ObjectMapper(), Optional.of(file.toString()));
    }

    private static final String ENTRIES = """
            [
              { "decade": 1980, "totals": { "albums": 2100, "firstYear": 1980 },
                "years": [ { "year": 1980, "albums": 1000, "share": 0.5 }, { "year": 1981, "albums": 1100 } ] },
              { "decade": 1990, "totals": { "albums": 3400 } }
            ]
            """;

    @Test
    void findsDecadeWithAndWithoutTrailingS() throws IOException {
        DecadeService service = load(ENTRIES);

        assertEquals(2, service.size());
        var eighties = service.findDecade("1980").orElseThrow();
        assertEquals(2100, eighties.get("totals").get("albums").asInt());
        assertEquals(1981, eighties.get("years").get(1).get("year").asInt());
        assertFalse(eighties.get("totals").has("firstYear"));
        assertFalse(eighties.get("years").get(0).has("share"));
        assertEquals(3400, service.findDecade("1990s").orElseThrow().get("totals").get("albums").asInt());
        assertTrue(service.findDecade("1970").isEmpty());
        assertTrue(service.findDecade("s").isEmpty());
    }

    @Test
    void stringDecadesWithSAreFoundAsIs() throws IOException {
        DecadeService service = load("""
                [ { "decade": "1980s", "totals": { "albums": 1 } } ]
                """);

        assertEquals(1, service.findDecade("1980s").orElseThrow().get("totals").get("albums").asInt());
    }

    @Test
    void resourceReturns400And404() throws IOException {
        DecadeResource resource = new DecadeResource();
        resource.decadeService = load(ENTRIES);

        assertEquals(1980, resource.getDecade("1980").get("decade").asInt());
        assertThrows(BadRequestException.class, () -> resource.getDecade(null));
        assertThrows(NotFoundException.class, () -> resource.getDecade("1970"));
    }
}
