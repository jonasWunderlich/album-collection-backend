package com.hss.city;

import com.hss.common.LookupIndex;
import com.hss.db.MusicDatabase;
import io.quarkus.runtime.Startup;
import jakarta.inject.Inject;
import jakarta.inject.Singleton;

import java.util.Optional;

/** Cities from the {@code city} table: keys and names indexed on startup, the city read per request. */
@Startup
@Singleton
public class CityService {

    static final String NAME = "name";
    static final String KEY = "key";

    private final MusicDatabase db;
    private final LookupIndex index = new LookupIndex();

    @Inject
    public CityService(MusicDatabase db) {
        this.db = db;
        for (String[] row : db.query("SELECT \"key\", name FROM city ORDER BY rowid", String[].class,
                rs -> new String[]{rs.getString(1), rs.getString(2)})) {
            index.add(KEY, row[0], row[0]);
            index.add(NAME, row[1], row[0]);
        }
    }

    /** The key takes precedence; a name that matches no city name is also tried as key. */
    public Optional<City> find(String name, String key) {
        Optional<String> found = key != null && !key.isBlank()
                ? index.find(KEY, key)
                : index.find(NAME, name).or(() -> index.find(KEY, name));
        return found.flatMap(k -> db.row("city", "SELECT * FROM city WHERE \"key\" = ?", City.class, k));
    }
}
