package com.hss.genre;

import com.hss.common.LookupIndex;
import com.hss.db.MusicDatabase;
import io.quarkus.runtime.Startup;
import jakarta.inject.Inject;
import jakarta.inject.Singleton;

import java.util.Optional;

/** Genres from the {@code genre} table: names indexed on startup, the genre read per request. */
@Startup
@Singleton
public class GenreService {

    private final MusicDatabase db;
    private final LookupIndex index = new LookupIndex();

    @Inject
    public GenreService(MusicDatabase db) {
        this.db = db;
        for (String name : db.query("SELECT name FROM genre", String.class, rs -> rs.getString(1))) {
            index.add("name", name, name);
        }
    }

    /** By name (exact match, case-insensitive); {@code key} is accepted as another name. */
    public Optional<Genre> find(String name, String key) {
        String value = key != null && !key.isBlank() ? key : name;
        return index.find("name", value)
                .flatMap(k -> db.row("genre", "SELECT * FROM genre WHERE name = ?", Genre.class, k));
    }
}
