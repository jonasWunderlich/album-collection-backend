package com.hss.publisher;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

class PublisherServiceTest {

    @TempDir
    Path tempDir;

    private PublisherService load(String json) throws IOException {
        Path file = tempDir.resolve("publisher.json");
        Files.writeString(file, json);
        return new PublisherService(new ObjectMapper(), Optional.of(file.toString()));
    }

    @Test
    void findsLabelByNameAndDiscogsId() throws IOException {
        PublisherService service = load("""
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
        PublisherService service = load("""
                [ { "name": "Warp Records", "discogsId": 1 }, { "name": "Sub Pop", "discogsId": 2 } ]
                """);

        assertEquals("Sub Pop", service.find("Warp Records", "2").orElseThrow().get("name").asText());
        assertEquals("Warp Records", service.find("Warp Records", null).orElseThrow().get("name").asText());
        assertTrue(service.find(null, null).isEmpty());
    }

    @Test
    void missingClasspathFileStartsEmpty() {
        PublisherService service = new PublisherService(new ObjectMapper(), Optional.empty());
        assertEquals(0, service.size());
        assertTrue(service.find("Warp Records", null).isEmpty());
    }

    @Test
    void parsesRealEntry() throws IOException {
        PublisherService service = load("""
                [
                  {
                    "name": "1 + 2 Records",
                    "discogsId": 46150,
                    "type": null,
                    "description": {},
                    "country": null,
                    "parentLabel": "Barn Homes",
                    "sublabels": [],
                    "genres": ["Rock", "Pop"],
                    "styles": ["Garage Rock", "Punk", "Power Pop"],
                    "links": [ { "portal": "discogs", "url": "https://www.discogs.com/label/46150" } ],
                    "firstYear": "1992",
                    "myRating": null,
                    "myRatedAlbums": 0,
                    "communityRating": 8.2,
                    "communityVotes": 21
                  }
                ]
                """);

        var byId = service.findByDiscogsId("46150").orElseThrow();
        assertEquals("1 + 2 Records", byId.get("name").asText());
        assertSame(byId, service.findByName("1 + 2 records").orElseThrow());
        assertEquals("Barn Homes", byId.get("parentLabel").asText());
        assertEquals("Power Pop", byId.get("styles").get(2).asText());
        assertEquals(8.2, byId.get("communityRating").asDouble());
        assertTrue(byId.get("myRating").isNull());
    }

    @Test
    void rejectsNonArrayFile() {
        assertThrows(IllegalStateException.class, () -> load("{ \"name\": \"Warp Records\" }"));
    }
}
