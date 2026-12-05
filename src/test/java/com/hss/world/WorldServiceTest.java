package com.hss.world;

import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.ws.rs.core.Response;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Optional;
import java.util.zip.GZIPInputStream;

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
    void returnsOnlyTheFieldsTheFrontendReads() throws IOException {
        String json = """
                { "countries": [ { "code": "Germany", "name": { "de": "Deutschland" }, "albums": 7473, "iso": "DE" } ],
                  "cities": [ { "name": "Köln", "key": "Köln, Germany", "albums": 3, "country": "Germany" } ],
                  "totals": { "albums": 1, "popularity": 40 },
                  "total": 1 }
                """;
        WorldResource resource = new WorldResource();
        resource.worldService = load(json);

        Response response = resource.getWorld(null, null);
        assertEquals(200, response.getStatus());
        assertEquals("application/json", response.getMediaType().toString());
        assertEquals("{\"countries\":[{\"code\":\"Germany\",\"name\":{\"de\":\"Deutschland\"},\"albums\":7473}]," +
                        "\"cities\":[{\"name\":\"Köln\",\"key\":\"Köln, Germany\",\"albums\":3}]," +
                        "\"totals\":{\"albums\":1}}",
                new String((byte[]) response.getEntity(), StandardCharsets.UTF_8));
    }

    @Test
    void returnsNotModifiedForMatchingETag() throws IOException {
        WorldResource resource = new WorldResource();
        resource.worldService = load("{ \"total\": 1 }");

        Response first = resource.getWorld(null, null);
        String etag = first.getHeaderString("ETag");
        assertNotNull(etag);
        assertEquals(304, resource.getWorld(etag, null).getStatus());
        assertEquals(304, resource.getWorld("W/" + etag, null).getStatus());
        assertEquals(200, resource.getWorld("\"other\"", null).getStatus());
    }

    @Test
    void returnsPrecompressedGzip() throws IOException {
        String json = "{\"countries\":[{\"code\":\"Köln\"}]}";
        WorldResource resource = new WorldResource();
        resource.worldService = load(json);

        Response response = resource.getWorld(null, "gzip, deflate, br");
        assertEquals("gzip", response.getHeaderString("Content-Encoding"));
        try (GZIPInputStream in = new GZIPInputStream(new ByteArrayInputStream((byte[]) response.getEntity()))) {
            assertEquals(json, new String(in.readAllBytes(), StandardCharsets.UTF_8));
        }
        assertNull(resource.getWorld(null, "gzip;q=0, br").getHeaderString("Content-Encoding"));
        assertNull(resource.getWorld(null, "identity").getHeaderString("Content-Encoding"));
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
