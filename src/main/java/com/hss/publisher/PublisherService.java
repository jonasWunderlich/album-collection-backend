package com.hss.publisher;

import com.hss.common.LookupService;
import com.hss.db.MusicDatabase;
import io.quarkus.runtime.Startup;
import jakarta.inject.Inject;
import jakarta.inject.Singleton;

import java.util.Optional;

import static com.hss.common.Texts.isBlank;

/**
 * Labels from the {@code label} table. On startup only names and Discogs ids are read into a lookup
 * index; the label itself is read from music.db per request.
 */
@Startup
@Singleton
public class PublisherService extends LookupService<Label> {

    @Inject
    public PublisherService(MusicDatabase db) {
        super(db, "label", NAME, Label.class);
        for (String[] row : db.query("SELECT name, CAST(discogsId AS TEXT) FROM label",
                rs -> new String[]{rs.getString(1), rs.getString(2)})) {
            index.add(NAME, row[0], row[0]);
            index.add(DISCOGS_ID, row[1], row[0]);
        }
    }

    /** By Discogs id if given, otherwise by name (exact match, case-insensitive). */
    public Optional<Label> find(String name, String discogsId) {
        return read(isBlank(discogsId) ? index.find(NAME, name) : index.find(DISCOGS_ID, discogsId));
    }
}
