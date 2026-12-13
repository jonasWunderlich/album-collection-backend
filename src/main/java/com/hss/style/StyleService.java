package com.hss.style;

import com.hss.common.NamedLookupService;
import com.hss.db.MusicDatabase;
import io.quarkus.runtime.Startup;
import jakarta.inject.Inject;
import jakarta.inject.Singleton;

/** Styles from the {@code style} table: names indexed on startup, the style read per request. */
@Startup
@Singleton
public class StyleService extends NamedLookupService<Style> {

    @Inject
    public StyleService(MusicDatabase db) {
        super(db, "style", Style.class);
    }
}
