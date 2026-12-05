package com.hss.decade;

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
 * Loads decade.json on startup and provides lookups by the {@code decade} field, e.g. {@code "decade": 1980}
 * (see {@link JsonEntityCatalog}).
 * <p>
 * {@code @Singleton} instead of {@code @ApplicationScoped}: the catalog has no no-args constructor, so it cannot be proxied.
 */
@Startup
@Singleton
public class DecadeService extends JsonEntityCatalog {

    static final String FILE_NAME = "decade.json";
    static final String DECADE = "decade";

    @Inject
    public DecadeService(
            ObjectMapper objectMapper,
            @ConfigProperty(name = "decade.json.path") Optional<String> externalPath) {
        super(objectMapper, FILE_NAME, externalPath, Map.of(DECADE, List.of(DECADE)), FrontendFields.DECADE);
    }

    /**
     * Finds a decade by its value, e.g. {@code 1980}. If nothing matches, a trailing "s" is dropped
     * and the lookup is tried again, so {@code 1980s} works as well.
     */
    public Optional<ObjectNode> findDecade(String decade) {
        return findBy(DECADE, decade).or(() -> {
            String trimmed = decade == null ? "" : decade.trim();
            return trimmed.toLowerCase().endsWith("s")
                    ? findBy(DECADE, trimmed.substring(0, trimmed.length() - 1))
                    : Optional.empty();
        });
    }
}
