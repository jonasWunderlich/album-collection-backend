package com.hss.common;

import com.hss.db.MusicDatabase;

import java.util.Optional;

/**
 * Base of the detail lookups (artist, label, genre, style, country, city): the subclass fills {@link #index} on
 * startup from a small query; a request finds the primary key there and reads only that one row.
 *
 * @param <T> model of a row
 */
public abstract class LookupService<T> {

    protected final MusicDatabase db;
    protected final LookupIndex index = new LookupIndex();

    /** Lookup names used in {@link #index}. */
    protected static final String NAME = "name";
    protected static final String KEY = "key";
    protected static final String DISCOGS_ID = "discogsId";

    private final String table;
    private final String sql;
    private final Class<T> type;

    protected LookupService(MusicDatabase db, String table, String primaryKey, Class<T> type) {
        this.db = db;
        this.table = table;
        this.sql = "SELECT * FROM " + table + " WHERE \"" + primaryKey + "\" = ?";
        this.type = type;
    }

    /** The row with this primary key. */
    protected Optional<T> read(Optional<String> primaryKey) {
        return primaryKey.flatMap(k -> db.row(table, sql, type, k));
    }
}
