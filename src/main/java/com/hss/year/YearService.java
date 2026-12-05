package com.hss.year;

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
 * Loads year.json on startup and provides lookups by the {@code year} field, e.g. {@code "year": 2026}
 * (see {@link JsonEntityCatalog}).
 * <p>
 * {@code @Singleton} instead of {@code @ApplicationScoped}: the catalog has no no-args constructor, so it cannot be proxied.
 */
@Startup
@Singleton
public class YearService extends JsonEntityCatalog {

    static final String FILE_NAME = "year.json";
    static final String YEAR = "year";

    @Inject
    public YearService(
            ObjectMapper objectMapper,
            @ConfigProperty(name = "year.json.path") Optional<String> externalPath) {
        super(objectMapper, FILE_NAME, externalPath, Map.of(YEAR, List.of(YEAR)), FrontendFields.YEAR);
    }

    public Optional<ObjectNode> findYear(String year) {
        return findBy(YEAR, year);
    }
}
