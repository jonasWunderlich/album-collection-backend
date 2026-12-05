package com.hss.common;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.jboss.logging.Logger;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;

/**
 * Base class for detail lookups backed by a JSON file that contains an array of entity objects
 * (countries.json, cities.json, genres.json, styles.json, ...).
 * <p>
 * Entries are kept as raw JSON objects, without having to mirror every field in a Java class. After the
 * indexes are built, every field that the frontend doesn't read is dropped (see {@link FrontendFields}). By default every entry is indexed by
 * its {@code name} and {@code key} fields (e.g. {@code "Osaka"} / {@code "Osaka, Japan"}); subclasses can
 * index other fields or add further lookup keys. Localized objects such as {@code {"en": "...", "de": "..."}}
 * are indexed in every language. Lookups are exact matches, ignoring case and surrounding whitespace.
 * If several entries share the same value, the first one in the file wins.
 * <p>
 * If the file does not exist (yet), the catalog starts empty and every lookup returns nothing.
 */
public abstract class JsonEntityCatalog {

    private static final Logger LOG = Logger.getLogger(JsonEntityCatalog.class);

    public static final String NAME = "name";
    public static final String KEY = "key";

    private final String fileName;
    private final List<ObjectNode> entries;
    private final Map<String, Map<String, ObjectNode>> indexes = new LinkedHashMap<>();

    /**
     * @param objectMapper mapper used to parse the file
     * @param fileName     name of the file on the classpath, e.g. {@code cities.json}
     * @param externalPath optional absolute path that overrides the classpath file
     * @param extraLookupKeys further lookup keys, or other fields for {@code name} / {@code key}:
     *                        lookup key → fields of an entry that provide its values
     * @param keptFields      the fields of an entry that are kept; all others are dropped after indexing
     */
    protected JsonEntityCatalog(ObjectMapper objectMapper,
                                String fileName,
                                Optional<String> externalPath,
                                Map<String, List<String>> extraLookupKeys,
                                FieldFilter keptFields) {
        this.fileName = fileName;
        this.entries = Collections.unmodifiableList(toEntries(load(objectMapper, fileName, externalPath)));

        Map<String, List<String>> lookupKeys = new LinkedHashMap<>();
        lookupKeys.put(NAME, List.of(NAME));
        lookupKeys.put(KEY, List.of(KEY));
        lookupKeys.putAll(extraLookupKeys); // may also override the fields used for name / key

        lookupKeys.forEach((key, fields) -> {
            Map<String, ObjectNode> index = new HashMap<>();
            for (ObjectNode entry : entries) {
                for (String value : texts(entry, fields)) {
                    index.putIfAbsent(normalize(value), entry);
                }
            }
            indexes.put(key, index);
        });

        entries.forEach(keptFields::apply);
    }

    /**
     * Finds an entry by one lookup key (case-insensitive, exact match).
     */
    public Optional<ObjectNode> findBy(String lookupKey, String value) {
        if (value == null || value.isBlank()) return Optional.empty();
        Map<String, ObjectNode> index = indexes.get(lookupKey);
        if (index == null) {
            throw new IllegalArgumentException("Unknown lookup key '" + lookupKey + "' for " + fileName);
        }
        return Optional.ofNullable(index.get(normalize(value)));
    }

    /**
     * Finds an entry by its {@code key} or {@code name}. The key takes precedence if both are given.
     * A name that matches no entry's {@code name} is also tried as a key, so {@code "Osaka, Japan"}
     * works as a name as well.
     */
    public Optional<ObjectNode> find(String name, String key) {
        if (key != null && !key.isBlank()) {
            return findBy(KEY, key);
        }
        return findBy(NAME, name).or(() -> findBy(KEY, name));
    }

    public int size() {
        return entries.size();
    }

    public String fileName() {
        return fileName;
    }

    // -------------------------------------------------------------------------
    // Helpers
    // -------------------------------------------------------------------------

    private static JsonNode load(ObjectMapper objectMapper, String fileName, Optional<String> externalPath) {
        try {
            if (externalPath.isPresent() && !externalPath.get().isBlank()) {
                return objectMapper.readTree(new File(externalPath.get()));
            }
            try (InputStream is = JsonEntityCatalog.class.getClassLoader().getResourceAsStream(fileName)) {
                if (is == null) {
                    LOG.warn(fileName + " not found on classpath; lookups will return 404 for every request. " +
                            "Set '" + fileName + ".path' in application.properties to point to the file.");
                    return objectMapper.createArrayNode();
                }
                return objectMapper.readTree(is);
            }
        } catch (IOException e) {
            throw new RuntimeException("Failed to load " + fileName, e);
        }
    }

    private List<ObjectNode> toEntries(JsonNode root) {
        if (root == null || !root.isArray()) {
            throw new IllegalStateException(fileName + " must contain a JSON array of objects.");
        }
        List<ObjectNode> result = new ArrayList<>();
        for (JsonNode node : root) {
            if (node.isObject()) result.add((ObjectNode) node);
        }
        return result;
    }

    /**
     * Collects the non-blank text values of the given fields. A field can be a plain value
     * ({@code "name": "Osaka"}) or a localized object ({@code "name": {"en": "Germany", "de": "Deutschland"}}),
     * in which case every language counts.
     */
    private static List<String> texts(ObjectNode node, List<String> fields) {
        List<String> result = new ArrayList<>();
        for (String field : fields) {
            JsonNode value = node.get(field);
            if (value == null) continue;
            if (value.isObject()) {
                value.elements().forEachRemaining(v -> addText(result, v));
            } else {
                addText(result, value);
            }
        }
        return result;
    }

    private static void addText(List<String> result, JsonNode value) {
        if (value.isValueNode() && !value.isNull() && !value.asText().isBlank()) {
            result.add(value.asText());
        }
    }

    private static String normalize(String s) {
        return s.trim().toLowerCase(Locale.ROOT);
    }
}
