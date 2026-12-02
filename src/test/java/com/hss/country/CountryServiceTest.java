package com.hss.country;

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

class CountryServiceTest {

    @TempDir
    Path tempDir;

    private CountryService load(String json) throws IOException {
        Path file = tempDir.resolve("countries.json");
        Files.writeString(file, json);
        return new CountryService(new ObjectMapper(), Optional.of(file.toString()));
    }

    // Format as in the real countries.json: "code" holds the name, "name" is localized, "iso" may be empty
    private static final String COUNTRIES = """
            [
              {
                "code": "Germany",
                "iso": "",
                "flag": "",
                "name": { "en": "Germany", "de": "Deutschland" },
                "lat": null,
                "description": {},
                "about": [],
                "albums": 7473,
                "decades": { "1930s": 7, "2020s": 1426 },
                "myRating": 6.1,
                "cities": [ { "name": "Berlin", "key": "Berlin, Germany", "albums": 2007 } ]
              },
              {
                "code": "Japan",
                "iso": "JP",
                "name": { "en": "Japan" },
                "albums": 1200
              }
            ]
            """;

    @Test
    void findsCountryByCodeLocalizedNameAndIso() throws IOException {
        CountryService service = load(COUNTRIES);

        assertEquals(2, service.size());
        var germany = service.find("Germany", null, null).orElseThrow();
        assertEquals(7473, germany.get("albums").asInt());
        assertEquals("Berlin, Germany", germany.get("cities").get(0).get("key").asText());
        assertTrue(germany.get("lat").isNull());
        assertSame(germany, service.find("deutschland", null, null).orElseThrow());
        assertSame(germany, service.find(null, "germany", null).orElseThrow());

        assertEquals("Japan", service.find(null, null, "jp").orElseThrow().get("code").asText());
        // empty iso values are not indexed
        assertTrue(service.find(null, null, "DE").isEmpty());
        assertTrue(service.find("France", null, null).isEmpty());
    }

    @Test
    void isoTakesPrecedence() throws IOException {
        CountryService service = load(COUNTRIES);
        assertEquals("Japan", service.find("Germany", null, "JP").orElseThrow().get("code").asText());
    }

    @Test
    void resourceReturns400And404() throws IOException {
        CountryResource resource = new CountryResource();
        resource.countryService = load(COUNTRIES);

        assertEquals("Japan", resource.getCountry(null, null, "JP").get("code").asText());
        assertThrows(BadRequestException.class, () -> resource.getCountry(null, null, null));
        assertThrows(NotFoundException.class, () -> resource.getCountry("France", null, null));
    }
}
