package com.hss.artist;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import org.eclipse.microprofile.config.inject.ConfigProperty;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;

/**
 * Loads albumArtists.json on startup and provides lookups by name or discogsId.
 * <p>
 * Entries are kept as raw JSON objects so that all details contained in the file
 * are returned unchanged, without having to mirror every field in a Java class.
 * <p>
 * Supported file layouts:
 * <ul>
 *     <li>an array of artist objects: {@code [ { "name": "...", "discogsId": 123, ... }, ... ]}</li>
 *     <li>an object keyed by artist name: {@code { "Artist Name": { "discogsId": 123, ... }, ... }}</li>
 * </ul>
 */
@ApplicationScoped
public class AlbumArtistService {

    /** Fields that may contain the artist's name, checked in this order. */
    static final List<String> NAME_FIELDS = List.of("name", "albumArtist", "artist");
    static final String DISCOGS_ID_FIELD = "discogsId";

    private final List<ObjectNode> artists;
    private final Map<String, ObjectNode> byName = new HashMap<>();
    private final Map<String, ObjectNode> byDiscogsId = new HashMap<>();

    @Inject
    public AlbumArtistService(
            ObjectMapper objectMapper,
            @ConfigProperty(name = "albumArtists.json.path") Optional<String> externalPath) {

        try {
            JsonNode root;
            if (externalPath.isPresent() && !externalPath.get().isBlank()) {
                // Allow overriding via config property (useful for integration tests / different envs)
                root = objectMapper.readTree(new File(externalPath.get()));
            } else {
                // Default: load from classpath resource
                try (InputStream is = getClass().getClassLoader().getResourceAsStream("albumArtists.json")) {
                    if (is == null) {
                        throw new IllegalStateException("albumArtists.json not found on classpath. " +
                                "Set 'albumArtists.json.path' in application.properties to point to the file.");
                    }
                    root = objectMapper.readTree(is);
                }
            }
            this.artists = Collections.unmodifiableList(toEntries(root));
        } catch (IOException e) {
            throw new RuntimeException("Failed to load albumArtists.json", e);
        }

        for (ObjectNode artist : artists) {
            String name = nameOf(artist);
            if (name != null) {
                byName.putIfAbsent(normalize(name), artist);
            }
            JsonNode id = artist.get(DISCOGS_ID_FIELD);
            if (id != null && !id.isNull() && !id.asText().isBlank()) {
                byDiscogsId.putIfAbsent(id.asText().trim(), artist);
            }
        }
    }

    /**
     * Finds an album artist by name (case-insensitive, exact match).
     */
    public Optional<ObjectNode> findByName(String name) {
        if (name == null || name.isBlank()) return Optional.empty();
        return Optional.ofNullable(byName.get(normalize(name)));
    }

    /**
     * Finds an album artist by its Discogs id.
     */
    public Optional<ObjectNode> findByDiscogsId(String discogsId) {
        if (discogsId == null || discogsId.isBlank()) return Optional.empty();
        return Optional.ofNullable(byDiscogsId.get(discogsId.trim()));
    }

    /**
     * Finds an album artist by name or discogsId; the discogsId takes precedence if both are given.
     */
    public Optional<ObjectNode> find(String name, String discogsId) {
        if (discogsId != null && !discogsId.isBlank()) {
            return findByDiscogsId(discogsId);
        }
        return findByName(name);
    }

    public int size() {
        return artists.size();
    }

    // -------------------------------------------------------------------------
    // Helpers
    // -------------------------------------------------------------------------

    private static List<ObjectNode> toEntries(JsonNode root) {
        List<ObjectNode> result = new ArrayList<>();
        if (root == null || root.isNull()) {
            return result;
        }
        if (root.isArray()) {
            for (JsonNode node : root) {
                if (node.isObject()) result.add((ObjectNode) node);
            }
        } else if (root.isObject()) {
            // Object keyed by artist name
            Iterator<Map.Entry<String, JsonNode>> fields = root.fields();
            while (fields.hasNext()) {
                Map.Entry<String, JsonNode> e = fields.next();
                if (e.getValue().isObject()) {
                    ObjectNode node = (ObjectNode) e.getValue();
                    if (nameOf(node) == null) {
                        node.put("name", e.getKey());
                    }
                    result.add(node);
                }
            }
        }
        return result;
    }

    private static String nameOf(ObjectNode node) {
        for (String field : NAME_FIELDS) {
            JsonNode value = node.get(field);
            if (value != null && value.isTextual() && !value.asText().isBlank()) {
                return value.asText();
            }
        }
        return null;
    }

    private static String normalize(String s) {
        return s.trim().toLowerCase(Locale.ROOT);
    }
}
