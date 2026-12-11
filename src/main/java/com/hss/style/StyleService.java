package com.hss.style;

import com.hss.common.LookupIndex;
import com.hss.db.MusicDatabase;
import io.quarkus.runtime.Startup;
import jakarta.inject.Inject;
import jakarta.inject.Singleton;

import java.util.Optional;

/** Styles from the {@code style} table: names indexed on startup, the style read per request. */
@Startup
@Singleton
public class StyleService {

    private final MusicDatabase db;
    private final LookupIndex index = new LookupIndex();

    @Inject
    public StyleService(MusicDatabase db) {
        this.db = db;
        for (String name : db.query("SELECT name FROM style", String.class, rs -> rs.getString(1))) {
            index.add("name", name, name);
        }
    }

    /** By name (exact match, case-insensitive); {@code key} is accepted as another name. */
    public Optional<Style> find(String name, String key) {
        String value = key != null && !key.isBlank() ? key : name;
        return index.find("name", value)
                .flatMap(k -> db.row("style", "SELECT * FROM style WHERE name = ?", Style.class, k));
    }
}
