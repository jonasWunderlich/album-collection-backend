package com.hss.style;

import io.quarkus.runtime.Startup;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.hss.common.FrontendFields;
import com.hss.common.JsonEntityCatalog;
import jakarta.inject.Inject;
import jakarta.inject.Singleton;
import org.eclipse.microprofile.config.inject.ConfigProperty;

import java.util.Map;
import java.util.Optional;

/**
 * Loads styles.json on startup and provides lookups by name or key
 * (see {@link JsonEntityCatalog}).
 * <p>
 * {@code @Singleton} instead of {@code @ApplicationScoped}: the catalog has no no-args constructor, so it cannot be proxied.
 */
@Startup
@Singleton
public class StyleService extends JsonEntityCatalog {

    static final String FILE_NAME = "styles.json";

    @Inject
    public StyleService(
            ObjectMapper objectMapper,
            @ConfigProperty(name = "styles.json.path") Optional<String> externalPath) {
        super(objectMapper, FILE_NAME, externalPath, Map.of(), FrontendFields.STYLE);
    }
}
