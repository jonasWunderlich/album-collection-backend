package com.hss.album;

import com.hss.db.MusicDatabase;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;

import java.util.Optional;

/** Reads one album with all details from music.db, per request. */
@ApplicationScoped
public class AlbumDetailService {

    @Inject
    MusicDatabase db;

    public Optional<AlbumDetail> find(String key) {
        if (key == null || key.isBlank()) return Optional.empty();
        return db.row("album", "SELECT * FROM album WHERE \"key\" = ?", AlbumDetail.class, key.trim());
    }
}
