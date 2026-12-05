package com.hss.album;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.hss.common.PagedResponse;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AlbumSerializationTest {

    private final ObjectMapper mapper = new ObjectMapper();

    @Test
    void emptyValuesAndFalseFlagsAreOmitted() throws Exception {
        Album album = new Album();
        album.artist = "Blur";
        album.title = "";
        album.genre = List.of();
        album.style = List.of("Britpop");
        album.rating = 0.0;
        album.releaseYear = 1994;
        album.favorite = false;
        album.owned = true;

        JsonNode json = mapper.valueToTree(album);

        assertEquals("Blur", json.get("artist").asText());
        assertEquals("Britpop", json.get("style").get(0).asText());
        assertEquals(1994, json.get("releaseYear").asInt());
        assertTrue(json.get("owned").asBoolean());
        // 0 is a real value and stays
        assertEquals(0.0, json.get("rating").asDouble());

        assertFalse(json.has("title"), "empty string");
        assertFalse(json.has("genre"), "empty list");
        assertFalse(json.has("city"), "null");
        assertFalse(json.has("favorite"), "false flag");
        assertFalse(json.has("hidden"), "null flag");
    }

    @Test
    void pagedResponseKeepsEmptyContent() throws Exception {
        JsonNode json = mapper.valueToTree(new PagedResponse<Album>(List.of(), 0, 20, 0));

        assertTrue(json.get("content").isArray());
        assertEquals(0, json.get("totalElements").asInt());
    }
}
