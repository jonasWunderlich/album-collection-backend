package com.hss.world;

import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.inject.Inject;
import jakarta.inject.Singleton;
import org.eclipse.microprofile.config.inject.ConfigProperty;
import org.jboss.logging.Logger;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Optional;

/**
 * Loads world.json once on startup and keeps it as raw bytes, so the endpoint can return
 * the complete file unchanged without re-serializing it on every request.
 * <p>
 * The content is parsed once to make sure it is valid JSON. If the file does not exist (yet),
 * the service starts empty and the endpoint returns 404.
 */
@Singleton
public class WorldService {

    private static final Logger LOG = Logger.getLogger(WorldService.class);

    static final String FILE_NAME = "world.json";

    private final byte[] content;

    @Inject
    public WorldService(
            ObjectMapper objectMapper,
            @ConfigProperty(name = "world.json.path") Optional<String> externalPath) {
        try {
            byte[] bytes;
            if (externalPath.isPresent() && !externalPath.get().isBlank()) {
                bytes = Files.readAllBytes(Path.of(externalPath.get()));
            } else {
                try (InputStream is = getClass().getClassLoader().getResourceAsStream(FILE_NAME)) {
                    if (is == null) {
                        LOG.warn(FILE_NAME + " not found on classpath; the /world endpoint will return 404. " +
                                "Set 'world.json.path' in application.properties to point to the file.");
                        bytes = null;
                    } else {
                        bytes = is.readAllBytes();
                    }
                }
            }
            if (bytes != null) {
                objectMapper.readTree(bytes); // fail fast on invalid JSON
            }
            this.content = bytes;
        } catch (IOException e) {
            throw new RuntimeException("Failed to load " + FILE_NAME, e);
        }
    }

    /**
     * The complete world.json as raw bytes, or empty if the file is missing.
     */
    public Optional<byte[]> content() {
        return Optional.ofNullable(content);
    }
}
