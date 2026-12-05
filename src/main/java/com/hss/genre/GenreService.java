package com.hss.genre;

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
 * Loads genres.json on startup and provides lookups by name or key
 * (see {@link JsonEntityCatalog}).
 * <p>
 * {@code @Singleton} instead of {@code @ApplicationScoped}: the catalog has no no-args constructor, so it cannot be proxied.
 */
@Startup
@Singleton
public class GenreService extends JsonEntityCatalog {

    static final String FILE_NAME = "genres.json";

    @Inject
    public GenreService(
            ObjectMapper objectMapper,
            @ConfigProperty(name = "genres.json.path") Optional<String> externalPath) {
        super(objectMapper, FILE_NAME, externalPath, Map.of(), FrontendFields.GENRE);
    }
}
