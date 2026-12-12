package com.hss.db;

import io.quarkus.test.common.QuarkusTestResourceLifecycleManager;

import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.Statement;
import java.util.Map;

/**
 * Builds a small music.db as described in docs/SQLITE-SCHNITTSTELLE.md before Quarkus starts in a test.
 * Applies to every @QuarkusTest (registered once with @QuarkusTestResource on {@link MusicDatabaseTest}).
 */
public class TestMusicDb implements QuarkusTestResourceLifecycleManager {

    public static final Path FILE = Path.of("target/test-music.db");

    @Override
    public Map<String, String> start() {
        try {
            create(FILE);
        } catch (Exception e) {
            throw new IllegalStateException("Cannot create test database", e);
        }
        return Map.of("music.db.path", FILE.toString());
    }

    @Override
    public void stop() {
    }

    public static void create(Path file) throws Exception {
        Files.createDirectories(file.toAbsolutePath().getParent());
        Files.deleteIfExists(file);
        try (Connection c = DriverManager.getConnection("jdbc:sqlite:" + file);
             Statement s = c.createStatement()) {
            s.execute("CREATE TABLE meta (key TEXT PRIMARY KEY, value TEXT)");
            s.execute("INSERT INTO meta VALUES ('schemaVersion', '1'), ('exportedAt', '2026-12-11T12:00:00')");
            s.execute("CREATE TABLE columnInfo (tableName TEXT, columnName TEXT, kind TEXT, position INTEGER)");

            table(c, "album", """
                    "key" TEXT PRIMARY KEY, artist TEXT, title TEXT, albumArtist TEXT, genre TEXT, style TEXT,
                    publisher TEXT, releaseYear TEXT, releaseDate TEXT, firstReleaseDate TEXT, releaseDateSource TEXT,
                    country TEXT, city TEXT, state TEXT, rating TEXT, addedDate TEXT, lastPlayedDate TEXT,
                    video TEXT, popularity INTEGER, owned INTEGER, wishlist INTEGER, favorite INTEGER, fan INTEGER,
                    reissue INTEGER, tino INTEGER, wire INTEGER, urlCover TEXT, thumbHash TEXT, urlWikipedia TEXT,
                    urlArtist TEXT, urlAlbum TEXT, urlVideo TEXT, discogs_artist_id TEXT, discogs_release_id TEXT,
                    type TEXT, releaseCountry TEXT, tracks TEXT, credits TEXT, bandcampCredits TEXT, notes TEXT,
                    videos TEXT, links TEXT, wikipedia TEXT, reviews TEXT, bandcamp TEXT, secondaryTypes TEXT,
                    futureColumn TEXT""",
                    "albumArtist genre style publisher tracks credits videos links wikipedia reviews bandcamp secondaryTypes",
                    "owned wishlist favorite fan reissue tino wire");
            s.execute("""
                    INSERT INTO album ("key", artist, title, albumArtist, genre, style, publisher, releaseYear,
                      releaseDate, country, city, state, rating, popularity, owned, favorite, urlCover, urlVideo,
                      discogs_release_id, type, releaseCountry, tracks, credits, links, wikipedia, bandcamp, futureColumn)
                    VALUES ('1979/germs--gi', 'Germs', '(GI)', '["Germs"]', '["Rock"]', '["Punk", "Hardcore"]',
                      '["Slash"]', '1979', '1979-10-01', 'US', 'Los Angeles', 'CA', '9', 60, 1, 1,
                      'cover/1979/germs--gi.webp', 'https://www.youtube.com/watch?v=x', '123', 'Album', 'US',
                      '[{"position": "A1", "title": "What We Do Is Secret", "duration": "0:42",
                         "credits": [{"name": "Pat Smear", "role": "Guitar"}]}]',
                      '[{"name": "Joan Jett", "role": "Producer"}]',
                      '[{"portal": "wikipedia", "lang": "de", "url": "https://de.wikipedia.org/wiki/GI"}]',
                      '[{"lang": "en", "title": "(GI)", "summary": "Debut album", "text": "Long text"}]',
                      '{"about": "Reissue", "albumId": 3061247337}', 'kept')""");
            s.execute("""
                    INSERT INTO album ("key", artist, title, albumArtist, genre, style, publisher, releaseYear,
                      country, city, rating, popularity, owned)
                    VALUES ('1979/joy-division--unknown-pleasures', 'Joy Division', 'Unknown Pleasures',
                      '["Joy Division"]', '["Rock"]', '["Post-Punk"]', '["Factory"]', '1979', 'UK', 'Manchester',
                      '10', 90, 1),
                      ('1980/joy-division--closer', 'Joy Division', 'Closer', '["Joy Division"]', '["Rock"]',
                      '["Post-Punk"]', '["Factory"]', '1980', 'UK', 'Manchester', '8', 80, 0),
                      ('1991/blur--leisure', 'Blur', 'Leisure', '["Blur"]', '["Rock"]', '["Britpop"]', '["Food"]',
                      '1991', 'UK', 'London', '6', 40, 0)""");

            table(c, "artist", """
                    name TEXT PRIMARY KEY, discogsId INTEGER, type TEXT, description TEXT, members TEXT, country TEXT,
                    city TEXT, genres TEXT, about TEXT, links TEXT, myRating REAL, albums INTEGER""",
                    "description members city genres about links", "");
            s.execute("""
                    INSERT INTO artist VALUES ('Germs', 123, 'Group', '{"en": "American punk band"}',
                      '["Darby Crash", {"name": "Pat Smear"}]', 'US',
                      '{"name": "Los Angeles", "key": "Los Angeles, US", "lat": 34.05, "lon": -118.24}',
                      '["Rock"]', '[{"portal": "wikipedia", "lang": "en", "text": "About Germs"}]',
                      '[{"portal": "discogs", "url": "https://www.discogs.com/artist/123"}]', 9.0, 1),
                      ('Joy Division', 456, 'Group', 'English rock band', NULL, 'UK', NULL, '["Rock"]', NULL, NULL,
                      9.0, 2)""");

            table(c, "label", "name TEXT PRIMARY KEY, discogsId INTEGER, sublabels TEXT, country TEXT",
                    "sublabels", "");
            s.execute("INSERT INTO label VALUES ('Factory', 7, '[{\"name\": \"Factory Benelux\"}]', 'UK')");

            table(c, "genre", "name TEXT PRIMARY KEY, origin TEXT, styles TEXT, decades TEXT, albums INTEGER",
                    "origin styles decades", "");
            s.execute("""
                    INSERT INTO genre VALUES ('Rock', '{"year": "1950", "countries": ["US"]}',
                      '[{"name": "Post-Punk", "albums": 2, "share": 0.5}]', '{"1970s": 2, "1980s": 1}', 4)""");
            table(c, "style", "name TEXT PRIMARY KEY, genres TEXT, albums INTEGER", "genres", "");
            s.execute("INSERT INTO style VALUES ('Post-Punk', '[{\"name\": \"Rock\", \"albums\": 2}]', 2)");

            table(c, "country", "code TEXT PRIMARY KEY, iso TEXT, name TEXT, bounds TEXT, albums INTEGER",
                    "name bounds", "");
            s.execute("""
                    INSERT INTO country VALUES ('UK', 'GB', '{"en": "United Kingdom", "de": "Vereinigtes Königreich"}',
                      '[[49.9, -8.6], [60.8, 1.8]]', 3)""");

            table(c, "city", "\"key\" TEXT PRIMARY KEY, name TEXT, country TEXT, share REAL, venues TEXT, scene TEXT",
                    "venues scene", "");
            s.execute("""
                    INSERT INTO city VALUES ('Manchester, UK', 'Manchester', 'UK', 'not a number',
                      '[{"name": "Haçienda", "lat": 53.47, "lon": -2.24, "opened": 1982, "historic": true}]',
                      '{"artists": [{"name": "Joy Division", "wikidata": "Q1"}]}'),
                      ('London, UK', 'London', 'UK', 0.25, NULL, NULL)""");

            table(c, "periodText", "kind TEXT, period INTEGER, lang TEXT, text TEXT, source TEXT, model TEXT, "
                    + "generatedAt TEXT, PRIMARY KEY (kind, period, lang)", "", "");
            s.execute("""
                    INSERT INTO periodText VALUES ('year', 1979, 'de', 'Das Jahr 1979', 'ai', 'claude', '2026-12-03'),
                      ('decade', 1970, 'de', 'Die 1970er', 'ai', 'claude', '2026-12-03')""");

            table(c, "overview", "name TEXT PRIMARY KEY, content TEXT", "content", "");
            s.execute("INSERT INTO overview VALUES ('world', '{\"totals\": {\"albums\": 4}}')");
        }
    }

    /** Creates a table and its columnInfo rows (json / boolean columns as given, the rest by declared type). */
    private static void table(Connection c, String name, String columns, String json, String bool) throws Exception {
        try (Statement s = c.createStatement()) {
            s.execute("CREATE TABLE " + name + " (" + columns + ")");
        }
        try (PreparedStatement p = c.prepareStatement("INSERT INTO columnInfo VALUES (?, ?, ?, 0)")) {
            for (String column : json.split(" ")) {
                if (column.isBlank()) continue;
                p.setString(1, name); p.setString(2, column); p.setString(3, "json"); p.executeUpdate();
            }
            for (String column : bool.split(" ")) {
                if (column.isBlank()) continue;
                p.setString(1, name); p.setString(2, column); p.setString(3, "boolean"); p.executeUpdate();
            }
        }
    }
}
