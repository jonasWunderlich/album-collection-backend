package com.hss.world;

import io.quarkus.runtime.Startup;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.hss.common.FrontendFields;
import jakarta.inject.Inject;
import jakarta.inject.Singleton;
import org.eclipse.microprofile.config.inject.ConfigProperty;
import org.jboss.logging.Logger;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.Optional;
import java.util.zip.GZIPOutputStream;

/**
 * Loads world.json once on startup and keeps it as raw bytes, so the endpoint doesn't
 * re-serialize it on every request.
 * <p>
 * The content is parsed once, fields the frontend doesn't read are dropped
 * (see {@link FrontendFields}), and the result is serialized once. If the file does not exist (yet),
 * the service starts empty and the endpoint returns 404.
 */
@Startup
@Singleton
public class WorldService {

    private static final Logger LOG = Logger.getLogger(WorldService.class);

    static final String FILE_NAME = "world.json";

    private final byte[] content;
    private final String etag;
    private final byte[] gzipped;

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
                JsonNode world = objectMapper.readTree(bytes); // fails fast on invalid JSON
                FrontendFields.WORLD.apply(world);
                bytes = objectMapper.writeValueAsBytes(world);
            }
            this.content = bytes;
            this.etag = bytes == null ? null : etagOf(bytes);
            this.gzipped = bytes == null ? null : gzip(bytes);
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

    /**
     * Entity tag of the content (hash of the file), or null if the file is missing.
     * Lets clients revalidate their cached copy instead of downloading the file again.
     */
    public String etag() {
        return etag;
    }

    /**
     * The complete world.json gzip-compressed once on startup, so it does not have to be compressed per request.
     */
    public Optional<byte[]> gzippedContent() {
        return Optional.ofNullable(gzipped);
    }

    private static byte[] gzip(byte[] bytes) throws IOException {
        ByteArrayOutputStream out = new ByteArrayOutputStream(bytes.length / 4);
        try (GZIPOutputStream gz = new GZIPOutputStream(out)) {
            gz.write(bytes);
        }
        return out.toByteArray();
    }

    private static String etagOf(byte[] bytes) {
        try {
            byte[] hash = MessageDigest.getInstance("SHA-256").digest(bytes);
            return HexFormat.of().formatHex(hash, 0, 16);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }
}
