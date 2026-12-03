package com.hss.album;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Optional;
import java.util.function.Consumer;

import static org.junit.jupiter.api.Assertions.assertEquals;

class AlbumServiceFilterTest {

    @TempDir
    Path tempDir;

    private AlbumService service;

    @BeforeEach
    void setUp() throws IOException {
        Path file = tempDir.resolve("library.json");
        Files.writeString(file, """
                [
                  { "artist": "Blur", "title": "Parklife", "country": "UK", "city": "London",
                    "albumArtist": ["Blur"], "genre": ["Rock"], "style": ["Britpop", "Alternative Rock"],
                    "publisher": ["Food"] },
                  { "artist": "Onuka", "title": "Vidlik", "country": "Ukraine", "city": "Kyiv",
                    "albumArtist": ["Onuka"], "genre": ["Electronic", "Folk Rock"], "style": ["Rock & Roll"],
                    "publisher": ["Food Music"] },
                  { "artist": "Blur & Friends", "title": "Parklife Live", "country": "UK", "city": "Londonderry",
                    "genre": ["Rock"], "style": ["Alternative"] }
                ]
                """);
        service = new AlbumService(new ObjectMapper(), Optional.of(file.toString()));
    }

    private List<String> titles(Consumer<AlbumFilterParams> setter) {
        AlbumFilterParams p = new AlbumFilterParams();
        p.size = 100;
        setter.accept(p);
        return service.getAlbums(p).content.stream().map(a -> a.title).toList();
    }

    @Test
    void countryMatchesWholeValueOnly() {
        assertEquals(List.of("Parklife", "Parklife Live"), titles(p -> p.country = "UK"));
        assertEquals(List.of("Parklife", "Parklife Live"), titles(p -> p.country = "uk"));
        assertEquals(List.of("Vidlik"), titles(p -> p.country = "Ukraine"));
        assertEquals(List.of(), titles(p -> p.country = "Ukr"));
    }

    @Test
    void scalarFiltersMatchExactlyIgnoringCase() {
        assertEquals(List.of("Parklife"), titles(p -> p.city = "london"));
        assertEquals(List.of("Parklife"), titles(p -> p.artist = "BLUR"));
        assertEquals(List.of("Parklife"), titles(p -> p.title = "parklife"));
    }

    @Test
    void listFiltersMatchWholeElements() {
        assertEquals(List.of("Parklife", "Parklife Live"), titles(p -> p.genre = "rock"));
        assertEquals(List.of("Parklife"), titles(p -> p.style = "alternative rock"));
        assertEquals(List.of("Parklife Live"), titles(p -> p.style = "Alternative"));
        assertEquals(List.of("Parklife"), titles(p -> p.publisher = "Food"));
    }

    @Test
    void albumArtistFallsBackToExactArtist() {
        assertEquals(List.of("Parklife"), titles(p -> p.albumArtist = "Blur"));
        assertEquals(List.of("Parklife Live"), titles(p -> p.albumArtist = "blur & friends"));
    }

    @Test
    void searchStillUsesContains() {
        assertEquals(List.of("Parklife", "Vidlik", "Parklife Live"), titles(p -> p.search = "uk"));
        assertEquals(List.of("Parklife", "Parklife Live"), titles(p -> p.search = "park"));
    }
}
