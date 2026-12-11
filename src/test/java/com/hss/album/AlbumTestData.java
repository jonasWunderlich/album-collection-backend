package com.hss.album;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

/** Builds an AlbumService from albums written as JSON (instead of a music.db). */
final class AlbumTestData {

    private static final ObjectMapper MAPPER = new ObjectMapper()
            .configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false);

    private AlbumTestData() {
    }

    static AlbumService service(Path jsonFile) throws IOException {
        List<Album> albums = MAPPER.readValue(Files.readString(jsonFile), new TypeReference<>() {});
        return new AlbumService(albums);
    }
}
