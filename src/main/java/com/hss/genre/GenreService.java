package com.hss.genre;

import com.hss.common.NamedLookupService;
import com.hss.db.MusicDatabase;
import io.quarkus.runtime.Startup;
import jakarta.inject.Inject;
import jakarta.inject.Singleton;

/** Genres from the {@code genre} table: names indexed on startup, the genre read per request. */
@Startup
@Singleton
public class GenreService extends NamedLookupService<Genre> {

    @Inject
    public GenreService(MusicDatabase db) {
        super(db, "genre", Genre.class);
    }
}
