package com.hss.album;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.hss.common.PagedResponse;
import jakarta.ws.rs.BadRequestException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.Consumer;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Date filters, sorting, pagination and parameter validation of {@link AlbumService}.
 */
class AlbumServiceQueryTest {

    @TempDir
    Path tempDir;

    private AlbumService service;

    @BeforeEach
    void setUp() throws IOException {
        Path file = tempDir.resolve("library.json");
        Files.writeString(file, """
                [
                  { "artist": "Can", "title": "Tago Mago", "genre": ["Rock"], "rating": 5,
                    "releaseDate": "1971-02-01", "addedDate": "2020-05-01 10:00:00", "lastPlayedDate": "2025-06-10 21:00:00" },
                  { "artist": "Neu!", "title": "Neu! 75", "genre": ["Rock", "Electronic"], "rating": 4,
                    "releaseDate": "1975-01-01", "addedDate": "2021-01-01 10:00:00", "lastPlayedDate": "2025-01-01 09:00:00" },
                  { "artist": "Cluster", "title": "Zuckerzeit", "genre": ["Electronic"], "rating": 4.5,
                    "releaseDate": "1974-01-01", "addedDate": "2019-03-01 10:00:00" },
                  { "artist": "Faust", "title": "Faust IV", "genre": ["Rock"], "hidden": true,
                    "releaseDate": "1973-01-01", "lastPlayedDate": "2025-07-01 09:00:00" },
                  { "artist": "Harmonia", "title": "Musik von Harmonia", "genre": ["Electronic"],
                    "releaseDate": "1974", "addedDate": "not a date" }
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
    void hiddenAlbumsAreNeverReturned() {
        assertEquals(List.of("Tago Mago", "Neu! 75", "Zuckerzeit", "Musik von Harmonia"), titles(p -> {}));
        assertEquals(List.of(), titles(p -> p.artist = "Faust"));
    }

    @Test
    void lastPlayedDateRange() {
        assertEquals(List.of("Tago Mago"), titles(p -> p.lastPlayedDateFrom = "2025-06-01"));
        assertEquals(List.of("Neu! 75"), titles(p -> p.lastPlayedDateTo = "2025-06-01"));
        assertEquals(List.of("Tago Mago", "Neu! 75"), titles(p -> {
            p.lastPlayedDateFrom = "2025-01-01";
            p.lastPlayedDateTo = "2025-06-10";
        }));
    }

    @Test
    void releaseAndAddedDateRanges() {
        assertEquals(List.of("Neu! 75", "Zuckerzeit"), titles(p -> p.releaseDateFrom = "1974-01-01"));
        assertEquals(List.of("Tago Mago", "Zuckerzeit"), titles(p -> p.addedDateTo = "2020-05-01"));
    }

    @Test
    void malformedDateParametersAreBadRequests() {
        assertThrows(BadRequestException.class, () -> titles(p -> p.addedDateFrom = "yesterday"));
        assertThrows(BadRequestException.class, () -> titles(p -> p.lastPlayedDateTo = "2025-13-01"));
    }

    @Test
    void negativePageIsBadRequest() {
        assertThrows(BadRequestException.class, () -> titles(p -> p.page = -1));
    }

    @Test
    void sortsAllAlbumsAndIndexHits() {
        assertEquals(List.of("Tago Mago", "Zuckerzeit", "Musik von Harmonia", "Neu! 75"),
                titles(p -> p.sortBy = "artist"));
        assertEquals(List.of("Tago Mago", "Zuckerzeit", "Neu! 75", "Musik von Harmonia"),
                titles(p -> { p.sortBy = "rating"; p.sortDir = "desc"; }));
        // genre filter uses the index; both the sorted index hits and the pre-sorted list give the same order
        assertEquals(List.of("Zuckerzeit", "Neu! 75", "Musik von Harmonia"),
                titles(p -> { p.genre = "electronic"; p.sortBy = "rating"; p.sortDir = "desc"; }));
        assertEquals(List.of("Neu! 75", "Tago Mago"),
                titles(p -> { p.genre = "rock"; p.sortBy = "releaseDate"; p.sortDir = "desc"; }));
    }

    @Test
    void paginates() {
        AlbumFilterParams p = new AlbumFilterParams();
        p.sortBy = "title";
        p.page = 1;
        p.size = 3;
        PagedResponse<Album> response = service.getAlbums(p);
        assertEquals(4, response.totalElements);
        assertEquals(2, response.totalPages);
        assertEquals(List.of("Zuckerzeit"), response.content.stream().map(a -> a.title).toList());
    }

    @Test
    void pageSizeIsCapped() throws IOException {
        List<String> albums = new ArrayList<>();
        for (int i = 0; i < AlbumService.MAX_PAGE_SIZE + 5; i++) {
            albums.add("{ \"artist\": \"A\", \"title\": \"T" + i + "\" }");
        }
        Path file = tempDir.resolve("big.json");
        Files.writeString(file, "[" + String.join(",", albums) + "]");
        AlbumService big = new AlbumService(new ObjectMapper(), Optional.of(file.toString()));

        AlbumFilterParams p = new AlbumFilterParams();
        p.size = 100_000;
        PagedResponse<Album> response = big.getAlbums(p);
        assertEquals(AlbumService.MAX_PAGE_SIZE, response.content.size());
        assertEquals(AlbumService.MAX_PAGE_SIZE, response.size);
        assertEquals(AlbumService.MAX_PAGE_SIZE + 5, response.totalElements);
    }

    @Test
    void resourcePassesLastPlayedDateToService() {
        AlbumResource resource = new AlbumResource();
        resource.albumService = service;
        PagedResponse<Album> response = resource.getAlbums(0, 20, null, "asc", null, null, null, null, null, null,
                null, null, null, null, null, null, null, null, null, null, null, null, null,
                null, null, null, null, "2025-06-01", null, null, null, null);
        assertEquals(List.of("Tago Mago"), response.content.stream().map(a -> a.title).toList());
    }
}
