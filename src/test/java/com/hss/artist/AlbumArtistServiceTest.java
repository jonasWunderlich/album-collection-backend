package com.hss.artist;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

class AlbumArtistServiceTest {

    @TempDir
    Path tempDir;

    private AlbumArtistService load(String json) throws IOException {
        Path file = tempDir.resolve("albumArtists.json");
        Files.writeString(file, json);
        return new AlbumArtistService(new ObjectMapper(), Optional.of(file.toString()));
    }

    @Test
    void findsArtistInArrayByNameAndDiscogsId() throws IOException {
        AlbumArtistService service = load("""
                [
                  { "name": "Can", "discogsId": 22917, "country": "Germany" },
                  { "name": "Neu!", "discogsId": "27389" }
                ]
                """);

        assertEquals(2, service.size());
        assertEquals("Germany", service.findByName("can").orElseThrow().get("country").asText());
        assertEquals("Can", service.findByDiscogsId("22917").orElseThrow().get("name").asText());
        assertEquals("Neu!", service.findByDiscogsId(" 27389 ").orElseThrow().get("name").asText());
        assertTrue(service.findByName("Faust").isEmpty());
        assertTrue(service.findByDiscogsId("1").isEmpty());
    }

    @Test
    void discogsIdTakesPrecedenceOverName() throws IOException {
        AlbumArtistService service = load("""
                [ { "name": "Can", "discogsId": 1 }, { "name": "Neu!", "discogsId": 2 } ]
                """);

        assertEquals("Neu!", service.find("Can", "2").orElseThrow().get("name").asText());
        assertEquals("Can", service.find("Can", null).orElseThrow().get("name").asText());
        assertTrue(service.find(null, null).isEmpty());
    }

    @Test
    void supportsObjectKeyedByName() throws IOException {
        AlbumArtistService service = load("""
                { "Kraftwerk": { "discogsId": 4654, "city": "Düsseldorf" } }
                """);

        assertEquals("Düsseldorf", service.findByName("KRAFTWERK").orElseThrow().get("city").asText());
        assertEquals("Kraftwerk", service.findByDiscogsId("4654").orElseThrow().get("name").asText());
    }
}
