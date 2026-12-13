package com.hss.common;

import com.hss.db.MusicDatabase;

import java.util.Optional;

import static com.hss.common.Texts.isBlank;

/** Lookup of a table whose primary key is its {@code name} (genre, style); {@code key} is another word for it. */
public abstract class NamedLookupService<T> extends LookupService<T> {

    protected NamedLookupService(MusicDatabase db, String table, Class<T> type) {
        super(db, table, NAME, type);
        for (String name : db.query("SELECT name FROM " + table, rs -> rs.getString(1))) {
            index.add(NAME, name, name);
        }
    }

    /** By name (exact match, case-insensitive); {@code key} takes precedence and is matched against the names. */
    public Optional<T> find(String name, String key) {
        return read(index.find(NAME, isBlank(key) ? name : key));
    }
}
