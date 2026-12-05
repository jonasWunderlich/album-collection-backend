package com.hss.publisher;

import io.quarkus.runtime.Startup;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.hss.common.FrontendFields;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import org.eclipse.microprofile.config.inject.ConfigProperty;
import org.jboss.logging.Logger;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;

/**
 * Loads publisher.json on startup and provides lookups by name or discogsId.
 * <p>
 * Works like {@link com.hss.artist.AlbumArtistService}: entries are kept as raw JSON objects;
 * fields the frontend doesn't read are dropped on load (see {@link FrontendFields}).
 * <p>
 * The file is an array of label objects: {@code [ { "name": "...", "discogsId": 123, ... }, ... ]}.
 * If the file does not exist (yet), the service starts empty and every lookup returns nothing.
 */
@Startup
@ApplicationScoped
public class PublisherService {

    private static final Logger LOG = Logger.getLogger(PublisherService.class);

    static final String FILE_NAME = "publisher.json";
    static final String NAME_FIELD = "name";
    static final String DISCOGS_ID_FIELD = "discogsId";

    private final List<ObjectNode> labels;
    private final Map<String, ObjectNode> byName = new HashMap<>();
    private final Map<String, ObjectNode> byDiscogsId = new HashMap<>();

    @Inject
    public PublisherService(
            ObjectMapper objectMapper,
            @ConfigProperty(name = "publisher.json.path") Optional<String> externalPath) {

        try {
            JsonNode root;
            if (externalPath.isPresent() && !externalPath.get().isBlank()) {
                root = objectMapper.readTree(new File(externalPath.get()));
            } else {
                try (InputStream is = getClass().getClassLoader().getResourceAsStream(FILE_NAME)) {
                    if (is == null) {
                        LOG.warn(FILE_NAME + " not found on classpath; the /publisher endpoint will return 404 for every request. " +
                                "Set 'publisher.json.path' in application.properties to point to the file.");
                        root = objectMapper.createArrayNode();
                    } else {
                        root = objectMapper.readTree(is);
                    }
                }
            }
            this.labels = Collections.unmodifiableList(toEntries(root));
        } catch (IOException e) {
            throw new RuntimeException("Failed to load " + FILE_NAME, e);
        }

        for (ObjectNode label : labels) {
            String name = nameOf(label);
            if (name != null) {
                byName.putIfAbsent(normalize(name), label);
            }
            JsonNode id = label.get(DISCOGS_ID_FIELD);
            if (id != null && !id.isNull() && !id.asText().isBlank()) {
                byDiscogsId.putIfAbsent(id.asText().trim(), label);
            }
        }
        labels.forEach(FrontendFields.PUBLISHER::apply);
    }

    /**
     * Finds a label by name (case-insensitive, exact match).
     */
    public Optional<ObjectNode> findByName(String name) {
        if (name == null || name.isBlank()) return Optional.empty();
        return Optional.ofNullable(byName.get(normalize(name)));
    }

    /**
     * Finds a label by its Discogs id.
     */
    public Optional<ObjectNode> findByDiscogsId(String discogsId) {
        if (discogsId == null || discogsId.isBlank()) return Optional.empty();
        return Optional.ofNullable(byDiscogsId.get(discogsId.trim()));
    }

    /**
     * Finds a label by name or discogsId; the discogsId takes precedence if both are given.
     */
    public Optional<ObjectNode> find(String name, String discogsId) {
        if (discogsId != null && !discogsId.isBlank()) {
            return findByDiscogsId(discogsId);
        }
        return findByName(name);
    }

    public int size() {
        return labels.size();
    }

    // -------------------------------------------------------------------------
    // Helpers
    // -------------------------------------------------------------------------

    private static List<ObjectNode> toEntries(JsonNode root) {
        List<ObjectNode> result = new ArrayList<>();
        if (root == null || !root.isArray()) {
            throw new IllegalStateException(FILE_NAME + " must contain a JSON array of label objects.");
        }
        for (JsonNode node : root) {
            if (node.isObject()) result.add((ObjectNode) node);
        }
        return result;
    }

    private static String nameOf(ObjectNode node) {
        JsonNode value = node.get(NAME_FIELD);
        if (value != null && value.isTextual() && !value.asText().isBlank()) {
            return value.asText();
        }
        return null;
    }

    private static String normalize(String s) {
        return s.trim().toLowerCase(Locale.ROOT);
    }
}
