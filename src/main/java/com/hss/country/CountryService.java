package com.hss.country;

import com.fasterxml.jackson.databind.JsonNode;
import com.hss.common.LookupIndex;
import com.hss.db.MusicDatabase;
import io.quarkus.runtime.Startup;
import jakarta.inject.Inject;
import jakarta.inject.Singleton;

import java.util.Optional;

/**
 * Countries from the {@code country} table. Code, ISO code and the names in every language are indexed on
 * startup; the country is read per request.
 */
@Startup
@Singleton
public class CountryService {

    static final String NAME = "name";
    static final String KEY = "key";
    static final String ISO = "iso";

    private final MusicDatabase db;
    private final LookupIndex index = new LookupIndex();

    @Inject
    public CountryService(MusicDatabase db) {
        this.db = db;
        for (String[] row : db.query("SELECT code, iso, name FROM country", String[].class,
                rs -> new String[]{rs.getString(1), rs.getString(2), rs.getString(3)})) {
            String code = row[0];
            index.add(KEY, code, code);
            index.add(NAME, code, code);
            index.add(ISO, row[1], code);
            if (row[2] != null) {
                JsonNode names = db.parseJson(row[2]);
                if (names.isObject()) names.elements().forEachRemaining(n -> index.add(NAME, n.asText(), code));
                else index.add(NAME, names.asText(), code);
            }
        }
    }

    /**
     * Precedence: iso, then key (= code), then name (code or a name in any language). A name that matches
     * nothing is also tried as key.
     */
    public Optional<Country> find(String name, String key, String iso) {
        Optional<String> code;
        if (iso != null && !iso.isBlank()) code = index.find(ISO, iso);
        else if (key != null && !key.isBlank()) code = index.find(KEY, key);
        else code = index.find(NAME, name).or(() -> index.find(KEY, name));
        return code.flatMap(c -> db.row("country", "SELECT * FROM country WHERE code = ?", Country.class, c));
    }
}
