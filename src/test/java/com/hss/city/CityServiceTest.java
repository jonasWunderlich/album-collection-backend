package com.hss.city;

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

class CityServiceTest {

    @TempDir
    Path tempDir;

    private CityService load(String json) throws IOException {
        Path file = tempDir.resolve("cities.json");
        Files.writeString(file, json);
        return new CityService(new ObjectMapper(), Optional.of(file.toString()));
    }

    private static final String CITIES = """
            [
              {
                "name": "Osaka",
                "key": "Osaka, Japan",
                "raw": ["Osaka"],
                "country": "Japan",
                "countryIso": "JP",
                "region": { "de": "Präfektur Osaka", "en": "Osaka Prefecture" },
                "lat": 34.6938,
                "lon": 135.5021,
                "scene": { "artists": [ { "name": "Boredoms", "wikidata": "Q1328096" } ], "genres": [] },
                "albums": 122,
                "firstYear": "1969",
                "decades": { "1990s": 26 },
                "myRating": 6.9
              },
              { "name": "Portland", "key": "Portland, United States", "country": "United States" },
              { "name": "Portland", "key": "Portland, United Kingdom", "country": "United Kingdom" }
            ]
            """;

    @Test
    void findsCityByNameAndKey() throws IOException {
        CityService service = load(CITIES);

        assertEquals(3, service.size());
        var osaka = service.find("osaka", null).orElseThrow();
        assertEquals(122, osaka.get("albums").asInt());
        assertEquals("Japan", osaka.get("country").asText());
        assertEquals("Boredoms", osaka.get("scene").get("artists").get(0).get("name").asText());
        // fields the frontend doesn't read are dropped
        assertFalse(osaka.has("countryIso"));
        assertFalse(osaka.has("raw"));
        assertFalse(osaka.get("scene").has("genres"));
        assertFalse(osaka.get("scene").get("artists").get(0).has("wikidata"));
        assertSame(osaka, service.find(null, "osaka, japan").orElseThrow());
        assertTrue(service.find("Kyoto", null).isEmpty());
    }

    @Test
    void keyResolvesAmbiguousNames() throws IOException {
        CityService service = load(CITIES);

        // name alone returns the first entry in the file
        assertEquals("United States", service.find("Portland", null).orElseThrow().get("country").asText());
        // key picks the specific one and takes precedence over name
        assertEquals("United Kingdom", service.find("Portland", "Portland, United Kingdom").orElseThrow().get("country").asText());
        // a key passed as name works too
        assertEquals("United Kingdom", service.find("Portland, United Kingdom", null).orElseThrow().get("country").asText());
    }

    @Test
    void resourceReturns400And404() throws IOException {
        CityResource resource = new CityResource();
        resource.cityService = load(CITIES);

        assertEquals("Osaka", resource.getCity(null, "Osaka, Japan").get("name").asText());
        assertThrows(BadRequestException.class, () -> resource.getCity(null, " "));
        assertThrows(NotFoundException.class, () -> resource.getCity("Kyoto", null));
    }

    @Test
    void rejectsNonArrayFile() {
        assertThrows(IllegalStateException.class, () -> load("{ \"name\": \"Osaka\" }"));
    }
}
