package com.hss.city;

import com.hss.common.LookupService;
import com.hss.db.MusicDatabase;
import io.quarkus.runtime.Startup;
import jakarta.inject.Inject;
import jakarta.inject.Singleton;

import java.util.Optional;

import static com.hss.common.Texts.isBlank;

/** Cities from the {@code city} table: keys and names indexed on startup, the city read per request. */
@Startup
@Singleton
public class CityService extends LookupService<City> {

    @Inject
    public CityService(MusicDatabase db) {
        super(db, "city", KEY, City.class);
        for (String[] row : db.query("SELECT \"key\", name FROM city ORDER BY rowid",
                rs -> new String[]{rs.getString(1), rs.getString(2)})) {
            index.add(KEY, row[0], row[0]);
            index.add(NAME, row[1], row[0]);
        }
    }

    /** The key takes precedence; a name that matches no city name is also tried as key. */
    public Optional<City> find(String name, String key) {
        return read(isBlank(key)
                ? index.find(NAME, name).or(() -> index.find(KEY, name))
                : index.find(KEY, key));
    }
}
