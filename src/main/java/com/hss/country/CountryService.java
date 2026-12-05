package com.hss.country;

import io.quarkus.runtime.Startup;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.hss.common.FrontendFields;
import com.hss.common.JsonEntityCatalog;
import jakarta.inject.Inject;
import jakarta.inject.Singleton;
import org.eclipse.microprofile.config.inject.ConfigProperty;

import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Loads countries.json on startup and provides lookups by name ({@code code} or localized {@code name}),
 * key or ISO code
 * (see {@link JsonEntityCatalog}).
 * <p>
 * {@code @Singleton} instead of {@code @ApplicationScoped}: the catalog has no no-args constructor, so it cannot be proxied.
 */
@Startup
@Singleton
public class CountryService extends JsonEntityCatalog {

    static final String FILE_NAME = "countries.json";

    /** Lookup key for the ISO 3166-1 code (field {@code iso}; may be empty in the file). */
    public static final String ISO = "iso";

    @Inject
    public CountryService(
            ObjectMapper objectMapper,
            @ConfigProperty(name = "countries.json.path") Optional<String> externalPath) {
        super(objectMapper, FILE_NAME, externalPath, Map.of(
                // "code" holds the country name ("Germany"), "name" is localized ({"en": "Germany"})
                NAME, List.of("code", "name"),
                KEY, List.of("key", "code"),
                ISO, List.of("iso")), FrontendFields.COUNTRY);
    }

    /**
     * Finds a country by its ISO code (case-insensitive), by key or by name.
     * Precedence: iso, then key, then name.
     */
    public Optional<ObjectNode> find(String name, String key, String iso) {
        if (iso != null && !iso.isBlank()) {
            return findBy(ISO, iso);
        }
        return find(name, key);
    }
}
