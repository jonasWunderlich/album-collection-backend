package com.hss.style;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.hss.common.JsonEntityCatalog;
import jakarta.inject.Inject;
import jakarta.inject.Singleton;
import org.eclipse.microprofile.config.inject.ConfigProperty;

import java.util.Map;
import java.util.Optional;

/**
 * Loads style.json on startup and provides lookups by name or key
 * (see {@link JsonEntityCatalog}).
 * <p>
 * {@code @Singleton} instead of {@code @ApplicationScoped}: the catalog has no no-args constructor, so it cannot be proxied.
 */
@Singleton
public class StyleService extends JsonEntityCatalog {

    static final String FILE_NAME = "style.json";

    @Inject
    public StyleService(
            ObjectMapper objectMapper,
            @ConfigProperty(name = "style.json.path") Optional<String> externalPath) {
        super(objectMapper, FILE_NAME, externalPath, Map.of());
    }
}
