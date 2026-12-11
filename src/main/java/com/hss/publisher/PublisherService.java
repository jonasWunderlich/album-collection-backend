package com.hss.publisher;

import com.hss.common.LookupIndex;
import com.hss.db.MusicDatabase;
import io.quarkus.runtime.Startup;
import jakarta.inject.Inject;
import jakarta.inject.Singleton;

import java.util.Optional;

/**
 * Labels from the {@code label} table. On startup only names and Discogs ids are read into a lookup index;
 * the label itself is read from music.db per request.
 */
@Startup
@Singleton
public class PublisherService {

    static final String NAME = "name";
    static final String DISCOGS_ID = "discogsId";

    private final MusicDatabase db;
    private final LookupIndex index = new LookupIndex();

    @Inject
    public PublisherService(MusicDatabase db) {
        this.db = db;
        for (String[] row : db.query("SELECT name, CAST(discogsId AS TEXT) FROM label", String[].class,
                rs -> new String[]{rs.getString(1), rs.getString(2)})) {
            index.add(NAME, row[0], row[0]);
            index.add(DISCOGS_ID, row[1], row[0]);
        }
    }

    /** By Discogs id if given, otherwise by name (exact match, case-insensitive). */
    public Optional<Label> find(String name, String discogsId) {
        Optional<String> key = discogsId != null && !discogsId.isBlank()
                ? index.find(DISCOGS_ID, discogsId)
                : index.find(NAME, name);
        return key.flatMap(k -> db.row("label", "SELECT * FROM label WHERE name = ?", Label.class, k));
    }
}
