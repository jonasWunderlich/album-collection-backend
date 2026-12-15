package com.hss.country;

import tools.jackson.databind.JsonNode;
import com.hss.common.LookupService;
import com.hss.db.MusicDatabase;
import io.quarkus.runtime.Startup;
import jakarta.inject.Inject;
import jakarta.inject.Singleton;

import java.util.Optional;

import static com.hss.common.Texts.isBlank;

/**
 * Countries from the {@code country} table. Code, ISO code and the names in every language are indexed on
 * startup; the country is read per request.
 */
@Startup
@Singleton
public class CountryService extends LookupService<Country> {

    private static final String ISO = "iso";

    @Inject
    public CountryService(MusicDatabase db) {
        super(db, "country", "code", Country.class);
        for (String[] row : db.query("SELECT code, iso, name FROM country",
                rs -> new String[]{rs.getString(1), rs.getString(2), rs.getString(3)})) {
            String code = row[0];
            index.add(KEY, code, code);
            index.add(NAME, code, code);
            index.add(ISO, row[1], code);
            if (row[2] != null) {
                JsonNode names = db.parseJson(row[2]);
                if (names.isObject()) names.values().forEach(n -> { if (n.isValueNode()) index.add(NAME, n.asString(), code); });
                else if (names.isValueNode()) index.add(NAME, names.asString(), code);
            }
        }
    }

    /**
     * Precedence: iso, then key (= code), then name (code or a name in any language). A name that matches
     * nothing is also tried as key.
     */
    public Optional<Country> find(String name, String key, String iso) {
        if (!isBlank(iso)) return read(index.find(ISO, iso));
        if (!isBlank(key)) return read(index.find(KEY, key));
        return read(index.find(NAME, name).or(() -> index.find(KEY, name)));
    }
}
