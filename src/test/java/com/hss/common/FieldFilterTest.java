package com.hss.common;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class FieldFilterTest {

    private final ObjectMapper mapper = new ObjectMapper();

    private String filter(FieldFilter filter, String json) throws Exception {
        JsonNode node = mapper.readTree(json);
        filter.apply(node);
        return mapper.writeValueAsString(node);
    }

    @Test
    void keepsListedFieldsAndSubFields() throws Exception {
        FieldFilter filter = FieldFilter.of("name", "description", "about.text", "members.name");

        assertEquals(
                "{\"name\":\"Can\",\"description\":{\"en\":\"band\",\"de\":\"Band\"}," +
                        "\"about\":[{\"text\":\"t\"}],\"members\":[\"Holger\",{\"name\":\"Irmin\"}]}",
                filter(filter, """
                        { "name": "Can", "tags": ["krautrock"],
                          "description": { "en": "band", "de": "Band" },
                          "about": [ { "text": "t", "title": "Can (band)" } ],
                          "members": [ "Holger", { "name": "Irmin", "wikidata": "Q1" } ] }
                        """));
    }

    @Test
    void filtersEveryObjectOfAnArray() throws Exception {
        assertEquals("[{\"a\":1},{\"a\":2},{}]",
                filter(FieldFilter.of("a"), "[ { \"a\": 1, \"b\": 1 }, { \"a\": 2 }, { \"b\": 3 } ]"));
    }

    @Test
    void artistAndLabelFieldsMatchTheFrontend() throws Exception {
        assertEquals("{\"name\":\"Blur\",\"discogsId\":1,\"genres\":[\"Rock\"],\"links\":[{\"portal\":\"wikipedia\",\"url\":\"u\"}]}",
                filter(FrontendFields.ALBUM_ARTIST, """
                        { "name": "Blur", "discogsId": 1, "aliases": ["Seymour"], "realname": "x",
                          "genres": ["Rock"], "links": [ { "portal": "wikipedia", "url": "u", "lang": "en" } ] }
                        """));
        assertEquals("{\"name\":\"Food\",\"firstYear\":1984}",
                filter(FrontendFields.PUBLISHER, "{ \"name\": \"Food\", \"firstYear\": 1984, \"lastYear\": 2000 }"));
    }
}
