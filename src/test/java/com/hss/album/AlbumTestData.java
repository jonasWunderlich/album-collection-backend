package com.hss.album;

import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.DeserializationFeature;
import tools.jackson.databind.json.JsonMapper;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

/** Builds an AlbumService from albums written as JSON (instead of a music.db). */
final class AlbumTestData {

    private static final JsonMapper MAPPER = JsonMapper.builder()
            .configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false)
            .build();

    private AlbumTestData() {
    }

    static AlbumService service(Path jsonFile) throws IOException {
        List<Album> albums = MAPPER.readValue(Files.readString(jsonFile), new TypeReference<>() {});
        return new AlbumService(albums);
    }
}
