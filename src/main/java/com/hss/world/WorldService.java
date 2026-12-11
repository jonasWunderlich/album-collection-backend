package com.hss.world;

import com.hss.db.MusicDatabase;
import jakarta.inject.Inject;
import jakarta.inject.Singleton;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.List;
import java.util.Optional;
import java.util.zip.GZIPOutputStream;

/**
 * The world overview from music.db ({@code overview.content} for {@code name = 'world'}, the former world.json).
 * Read once on first use and kept as raw and gzip-compressed bytes, so the endpoint returns it unchanged without
 * re-serializing or compressing it per request. If the row is missing, the endpoint returns 404.
 */
@Singleton
public class WorldService {

    private final MusicDatabase db;
    private volatile Loaded loaded;

    private record Loaded(byte[] content, String etag, byte[] gzipped) {}

    @Inject
    public WorldService(MusicDatabase db) {
        this.db = db;
    }

    /** Reads the overview on first use; it only changes with a new music.db, which needs a restart. */
    private Loaded loaded() {
        Loaded current = loaded;
        if (current == null) {
            synchronized (this) {
                if (loaded == null) {
                    List<String> rows = db.query("SELECT content FROM overview WHERE name = 'world'", String.class,
                            rs -> rs.getString(1));
                    String text = rows.isEmpty() ? null : rows.get(0);
                    if (text == null || text.isBlank()) {
                        loaded = new Loaded(null, null, null);
                    } else {
                        byte[] bytes = text.getBytes(StandardCharsets.UTF_8);
                        try {
                            loaded = new Loaded(bytes, etagOf(bytes), gzip(bytes));
                        } catch (IOException e) {
                            throw new UncheckedIOException(e);
                        }
                    }
                }
                current = loaded;
            }
        }
        return current;
    }

    /**
     * The world overview as raw bytes, or empty if the file is missing.
     */
    public Optional<byte[]> content() {
        return Optional.ofNullable(loaded().content());
    }

    /**
     * Entity tag of the content (hash of the file), or null if the file is missing.
     * Lets clients revalidate their cached copy instead of downloading the file again.
     */
    public String etag() {
        return loaded().etag();
    }

    /**
     * The world overview gzip-compressed once on startup, so it does not have to be compressed per request.
     */
    public Optional<byte[]> gzippedContent() {
        return Optional.ofNullable(loaded().gzipped());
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
