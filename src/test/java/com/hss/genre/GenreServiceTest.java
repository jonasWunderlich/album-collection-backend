package com.hss.genre;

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

class GenreServiceTest {

    @TempDir
    Path tempDir;

    private GenreService load(String json) throws IOException {
        Path file = tempDir.resolve("genres.json");
        Files.writeString(file, json);
        return new GenreService(new ObjectMapper(), Optional.of(file.toString()));
    }

    private static final String ENTRIES = """
            [
              { "name": "Rock", "albums": 3987, "topArtists": [ { "name": "Can", "albums": 30 } ] },
              { "name": "Electronic", "key": "electronic", "albums": 3206 }
            ]
            """;

    @Test
    void findsGenreByNameAndKey() throws IOException {
        GenreService service = load(ENTRIES);

        assertEquals(2, service.size());
        var first = service.find("ROCK", null).orElseThrow();
        assertEquals(3987, first.get("albums").asInt());
        assertEquals("Can", first.get("topArtists").get(0).get("name").asText());
        assertEquals("Electronic", service.find(null, "electronic").orElseThrow().get("name").asText());
        assertTrue(service.find("Unknown", null).isEmpty());
    }

    @Test
    void resourceReturns400And404() throws IOException {
        GenreResource resource = new GenreResource();
        resource.genreService = load(ENTRIES);

        assertEquals("Rock", resource.getGenre("Rock", null).get("name").asText());
        assertThrows(BadRequestException.class, () -> resource.getGenre(null, null));
        assertThrows(NotFoundException.class, () -> resource.getGenre("Unknown", null));
    }
}
