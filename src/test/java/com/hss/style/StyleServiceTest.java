package com.hss.style;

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

class StyleServiceTest {

    @TempDir
    Path tempDir;

    private StyleService load(String json) throws IOException {
        Path file = tempDir.resolve("styles.json");
        Files.writeString(file, json);
        return new StyleService(new ObjectMapper(), Optional.of(file.toString()));
    }

    private static final String ENTRIES = """
            [
              { "name": "Post Rock", "albums": 3987, "topArtists": [ { "name": "Can", "albums": 30 } ] },
              { "name": "Krautrock", "key": "krautrock", "albums": 3206 }
            ]
            """;

    @Test
    void findsStyleByNameAndKey() throws IOException {
        StyleService service = load(ENTRIES);

        assertEquals(2, service.size());
        var first = service.find("POST ROCK", null).orElseThrow();
        assertEquals(3987, first.get("albums").asInt());
        assertEquals("Can", first.get("topArtists").get(0).get("name").asText());
        assertEquals("Krautrock", service.find(null, "krautrock").orElseThrow().get("name").asText());
        assertTrue(service.find("Unknown", null).isEmpty());
    }

    @Test
    void resourceReturns400And404() throws IOException {
        StyleResource resource = new StyleResource();
        resource.styleService = load(ENTRIES);

        assertEquals("Post Rock", resource.getStyle("Post Rock", null).get("name").asText());
        assertThrows(BadRequestException.class, () -> resource.getStyle(null, null));
        assertThrows(NotFoundException.class, () -> resource.getStyle("Unknown", null));
    }
}
