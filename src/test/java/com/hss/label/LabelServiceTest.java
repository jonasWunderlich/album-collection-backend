package com.hss.label;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

class LabelServiceTest {

    @TempDir
    Path tempDir;

    private LabelService load(String json) throws IOException {
        Path file = tempDir.resolve("labels.json");
        Files.writeString(file, json);
        return new LabelService(new ObjectMapper(), Optional.of(file.toString()));
    }

    @Test
    void findsLabelByNameAndDiscogsId() throws IOException {
        LabelService service = load("""
                [
                  { "name": "Warp Records", "discogsId": 23528, "country": "UK" },
                  { "name": "Sub Pop", "discogsId": "1594" }
                ]
                """);

        assertEquals(2, service.size());
        assertEquals("UK", service.findByName("warp records").orElseThrow().get("country").asText());
        assertEquals("Warp Records", service.findByDiscogsId("23528").orElseThrow().get("name").asText());
        assertEquals("Sub Pop", service.findByDiscogsId(" 1594 ").orElseThrow().get("name").asText());
        assertTrue(service.findByName("Matador").isEmpty());
        assertTrue(service.findByDiscogsId("1").isEmpty());
    }

    @Test
    void discogsIdTakesPrecedenceOverName() throws IOException {
        LabelService service = load("""
                [ { "name": "Warp Records", "discogsId": 1 }, { "name": "Sub Pop", "discogsId": 2 } ]
                """);

        assertEquals("Sub Pop", service.find("Warp Records", "2").orElseThrow().get("name").asText());
        assertEquals("Warp Records", service.find("Warp Records", null).orElseThrow().get("name").asText());
        assertTrue(service.find(null, null).isEmpty());
    }

    @Test
    void missingClasspathFileStartsEmpty() {
        LabelService service = new LabelService(new ObjectMapper(), Optional.empty());
        assertEquals(0, service.size());
        assertTrue(service.find("Warp Records", null).isEmpty());
    }

    @Test
    void rejectsNonArrayFile() {
        assertThrows(IllegalStateException.class, () -> load("{ \"name\": \"Warp Records\" }"));
    }
}
