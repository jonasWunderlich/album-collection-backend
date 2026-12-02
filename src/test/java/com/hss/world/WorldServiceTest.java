package com.hss.world;

import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.ws.rs.core.Response;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

class WorldServiceTest {

    @TempDir
    Path tempDir;

    private WorldService load(String json) throws IOException {
        Path file = tempDir.resolve("world.json");
        Files.writeString(file, json);
        return new WorldService(new ObjectMapper(), Optional.of(file.toString()));
    }

    @Test
    void returnsCompleteFileUnchanged() throws IOException {
        String json = """
                { "countries": [ { "code": "Germany", "albums": 7473 } ], "total": 1, "name": "Köln" }
                """;
        WorldResource resource = new WorldResource();
        resource.worldService = load(json);

        Response response = resource.getWorld();
        assertEquals(200, response.getStatus());
        assertEquals("application/json", response.getMediaType().toString());
        assertEquals(json, new String((byte[]) response.getEntity(), StandardCharsets.UTF_8));
    }

    @Test
    void acceptsArrays() throws IOException {
        assertTrue(load("[1, 2, 3]").content().isPresent());
    }

    @Test
    void rejectsInvalidJson() {
        assertThrows(RuntimeException.class, () -> load("{ not json"));
    }
}
