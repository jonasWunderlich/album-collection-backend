package com.hss.album;

import com.hss.common.PagedResponse;
import com.hss.db.MusicDatabase;
import io.quarkus.runtime.Startup;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.ws.rs.BadRequestException;
import org.jboss.logging.Logger;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Function;
import java.util.function.ToIntFunction;
import java.util.function.Predicate;

/**
 * Loads the album list (list columns of the {@code album} table in music.db) on startup and provides filtering,
 * sorting and pagination.
 * <p>
 * Everything that does not depend on the request is computed once while loading, so a request only
 * compares prepared values:
 * <ul>
 *   <li>every album gets a lower-case search text and lower-case filter values,</li>
 *   <li>release, added and last played dates are parsed once (stored as epoch days),</li>
 *   <li>indexes map each artist, country, city, genre, style and publisher to its albums,</li>
 *   <li>the albums are sorted once per sort field and direction, the first time that sort is requested.</li>
 * </ul>
 * Repeated strings (countries, genres, labels, ...) are shared between albums, which keeps the
 * additional memory small.
 */
@Startup
@ApplicationScoped
public class AlbumService {

    private static final Logger LOG = Logger.getLogger(AlbumService.class);

    /** Requests for larger pages are cut down to this size. */
    public static final int MAX_PAGE_SIZE = 1000;

    /** Use a pre-sorted list instead of sorting the index hits once they make up more than 1/N of all albums. */
    private static final int PRESORTED_THRESHOLD_DIVISOR = 8;

    /** All albums in database order, with their prepared values. */
    private final List<Entry> entries;

    private final Map<String, List<Entry>> byArtist;
    private final Map<String, List<Entry>> byCountry;
    private final Map<String, List<Entry>> byCity;
    private final Map<String, List<Entry>> byGenre;
    private final Map<String, List<Entry>> byStyle;
    private final Map<String, List<Entry>> byPublisher;

    /** "field:asc" / "field:desc" → all albums in that order, same order as a stable per-request sort. */
    private final Map<String, List<Entry>> sorted = new ConcurrentHashMap<>();

    /** The list columns of the album table; the details are read per album (AlbumDetailService). */
    static final String LIST_SQL = """
            SELECT "key", artist, title, albumArtist, genre, style, publisher, releaseYear, releaseDate,
                   firstReleaseDate, country, city, state, rating, addedDate, lastPlayedDate, popularity,
                   owned, wishlist, favorite, fan, reissue, tino, wire,
                   urlCover, thumbHash, urlVideo, urlAlbum, urlArtist, urlWikipedia
            FROM album
            ORDER BY rowid
            """;

    @Inject
    public AlbumService(MusicDatabase db) {
        this(db.query(LIST_SQL, Album.class, rs -> readAlbum(db, rs)));
    }

    /** Builds the indexes for the given albums (in this order). */
    AlbumService(List<Album> loaded) {
        Map<String, String> pool = new HashMap<>();
        List<Entry> visible = new ArrayList<>(loaded.size());
        for (Album album : loaded) {
            if (album != null) {
                shareStrings(album, pool);
                visible.add(new Entry(album, pool));
            }
        }
        this.entries = Collections.unmodifiableList(visible);

        this.byArtist = index(e -> single(e.artist));
        this.byCountry = index(e -> single(e.country));
        this.byCity = index(e -> single(e.city));
        this.byGenre = index(e -> e.genres);
        this.byStyle = index(e -> e.styles);
        this.byPublisher = index(e -> e.publishers);

        LOG.infof("Loaded %d albums from music.db", entries.size());
    }

    /** All albums in database order (for statistics such as the year and decade summaries). */
    public List<Album> all() {
        List<Album> result = new ArrayList<>(entries.size());
        for (Entry e : entries) result.add(e.album);
        return result;
    }

    private static Album readAlbum(MusicDatabase db, ResultSet rs) throws SQLException {
        Album a = new Album();
        a.key = rs.getString("key");
        a.artist = rs.getString("artist");
        a.title = rs.getString("title");
        a.albumArtist = db.stringList(rs.getString("albumArtist"));
        a.genre = db.stringList(rs.getString("genre"));
        a.style = db.stringList(rs.getString("style"));
        a.publisher = db.stringList(rs.getString("publisher"));
        a.releaseYear = parseInteger(rs.getString("releaseYear"));
        a.releaseDate = rs.getString("releaseDate");
        a.firstReleaseDate = rs.getString("firstReleaseDate");
        a.country = rs.getString("country");
        a.city = rs.getString("city");
        a.state = rs.getString("state");
        a.rating = parseDouble(rs.getString("rating"));
        a.addedDate = rs.getString("addedDate");
        a.lastPlayedDate = rs.getString("lastPlayedDate");
        a.popularity = parseInteger(rs.getString("popularity"));
        a.owned = bool(rs, "owned");
        a.wishlist = bool(rs, "wishlist");
        a.favorite = bool(rs, "favorite");
        a.fan = bool(rs, "fan");
        a.reissue = bool(rs, "reissue");
        a.tino = bool(rs, "tino");
        a.wire = bool(rs, "wire");
        a.urlCover = rs.getString("urlCover");
        a.thumbHash = rs.getString("thumbHash");
        a.urlVideo = blankToNull(rs.getString("urlVideo"));
        a.urlAlbum = rs.getString("urlAlbum");
        a.urlArtist = rs.getString("urlArtist");
        a.urlWikipedia = rs.getString("urlWikipedia");
        return a;
    }

    private static Boolean bool(ResultSet rs, String column) throws SQLException {
        int value = rs.getInt(column);
        return rs.wasNull() ? null : value != 0;
    }

    static Integer parseInteger(String value) {
        if (value == null || value.isBlank()) return null;
        try {
            return (int) Double.parseDouble(value.trim());
        } catch (NumberFormatException e) {
            return null;
        }
    }

    static Double parseDouble(String value) {
        if (value == null || value.isBlank()) return null;
        try {
            return Double.parseDouble(value.trim());
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private static String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value;
    }

    /**
     * Applies all filters, sorts, and paginates the album list.
     *
     * @throws BadRequestException if a parameter is invalid (negative page, malformed date)
     */
    public PagedResponse<Album> getAlbums(AlbumFilterParams p) {
        if (p.page < 0) {
            throw new BadRequestException("'page' must not be negative.");
        }
        if (p.size < 0) {
            throw new BadRequestException("'size' must not be negative.");
        }
        int size = Math.min(p.size, MAX_PAGE_SIZE);

        Predicate<Entry> filter = buildFilter(p);
        Source source = chooseSource(p);

        // ---- Collect only the requested page, count the rest ----
        long fromIndex = (long) p.page * size;
        long toIndex = fromIndex + size;
        List<Album> page = new ArrayList<>(Math.min(size, 64));
        long total = 0;

        if (source.sorted) {
            for (Entry e : source.entries) {
                if (filter.test(e)) {
                    if (total >= fromIndex && total < toIndex) page.add(e.album);
                    total++;
                }
            }
        } else {
            // Few index hits: filter them and sort the remaining ones
            List<Entry> matches = new ArrayList<>();
            for (Entry e : source.entries) {
                if (filter.test(e)) matches.add(e);
            }
            matches.sort(Comparator.comparing(e -> e.album, sortComparator(p)));
            total = matches.size();
            for (long i = fromIndex; i < Math.min(toIndex, total); i++) {
                page.add(matches.get((int) i).album);
            }
        }

        return new PagedResponse<>(page, p.page, size, total);
    }

    // -------------------------------------------------------------------------
    // Candidate selection
    // -------------------------------------------------------------------------

    private record Source(List<Entry> entries, boolean sorted) {}

    /**
     * Picks the smallest list of candidates that the filters allow: the smallest index hit list of the
     * exact-match filters, or all albums. If a sort is requested and the hits are many, the pre-sorted
     * list is scanned instead, so nothing has to be sorted per request.
     */
    private Source chooseSource(AlbumFilterParams p) {
        List<Entry> smallest = null;
        smallest = smaller(smallest, byArtist, p.artist);
        smallest = smaller(smallest, byCountry, p.country);
        smallest = smaller(smallest, byCity, p.city);
        smallest = smaller(smallest, byGenre, p.genre);
        smallest = smaller(smallest, byStyle, p.style);
        smallest = smaller(smallest, byPublisher, p.publisher);
        // albumArtist and title have no index: albumArtist falls back to the artist field, titles are unique

        List<Entry> sorted = presorted(p);
        if (sorted == null) {
            return new Source(smallest != null ? smallest : entries, true);
        }
        if (smallest != null && smallest.size() <= entries.size() / PRESORTED_THRESHOLD_DIVISOR) {
            return new Source(smallest, false);
        }
        return new Source(sorted, true);
    }

    private static List<Entry> smaller(List<Entry> current, Map<String, List<Entry>> index, String query) {
        if (query == null) return current;
        List<Entry> hits = index.getOrDefault(normalize(query), List.of());
        return current == null || hits.size() < current.size() ? hits : current;
    }

    /** All albums in the requested order (computed on first use), or null if no known sort field is given. */
    private List<Entry> presorted(AlbumFilterParams p) {
        if (p.sortBy == null || buildComparator(p.sortBy) == null) return null;
        boolean desc = "desc".equalsIgnoreCase(p.sortDir);
        return sorted.computeIfAbsent(p.sortBy + (desc ? ":desc" : ":asc"), k -> {
            List<Entry> list = new ArrayList<>(entries);
            list.sort(Comparator.comparing(e -> e.album, sortComparator(p)));
            return Collections.unmodifiableList(list);
        });
    }

    private static Comparator<Album> sortComparator(AlbumFilterParams p) {
        Comparator<Album> comparator = p.sortBy != null ? buildComparator(p.sortBy) : null;
        if (comparator == null) {
            return (a, b) -> 0; // keep file order
        }
        return "desc".equalsIgnoreCase(p.sortDir) ? comparator.reversed() : comparator;
    }

    // -------------------------------------------------------------------------
    // Filters
    // -------------------------------------------------------------------------

    private static Predicate<Entry> buildFilter(AlbumFilterParams p) {
        List<Predicate<Entry>> filters = new ArrayList<>();

        // ---- Global Search Filter: every word must occur somewhere (AND) ----
        if (p.search != null && !p.search.isBlank()) {
            String[] keywords = normalize(p.search).split("\\s+");
            filters.add(e -> {
                for (String keyword : keywords) {
                    if (!e.searchText.contains(keyword)) return false;
                }
                return true;
            });
        }

        // ---- String filters (exact match, case-insensitive; list fields match whole elements) ----
        if (p.artist != null) {
            String q = normalize(p.artist);
            filters.add(e -> q.equals(e.artist));
        }
        if (p.albumArtist != null) {
            String q = normalize(p.albumArtist);
            filters.add(e -> e.albumArtists.isEmpty() ? q.equals(e.artist) : e.albumArtists.contains(q));
        }
        if (p.title != null) {
            String q = p.title.trim();
            filters.add(e -> e.album.title != null && e.album.title.trim().equalsIgnoreCase(q));
        }
        if (p.country != null) {
            String q = normalize(p.country);
            filters.add(e -> q.equals(e.country));
        }
        if (p.city != null) {
            String q = normalize(p.city);
            filters.add(e -> q.equals(e.city));
        }
        if (p.genre != null) {
            String q = normalize(p.genre);
            filters.add(e -> e.genres.contains(q));
        }
        if (p.style != null) {
            String q = normalize(p.style);
            filters.add(e -> e.styles.contains(q));
        }
        if (p.publisher != null) {
            String q = normalize(p.publisher);
            filters.add(e -> e.publishers.contains(q));
        }

        // ---- Boolean filters ----
        if (p.reissue != null) filters.add(e -> p.reissue.equals(e.album.reissue));
        if (p.fan != null) filters.add(e -> p.fan.equals(e.album.fan));
        if (p.favorite != null) filters.add(e -> p.favorite.equals(e.album.favorite));
        if (p.owned != null) filters.add(e -> p.owned.equals(e.album.owned));
        if (p.tino != null) filters.add(e -> p.tino.equals(e.album.tino));
        if (p.wire != null) filters.add(e -> p.wire.equals(e.album.wire));
        if (p.wishlist != null) filters.add(e -> p.wishlist.equals(e.album.wishlist));
        if (p.hasVideo != null) filters.add(e -> p.hasVideo == (e.album.urlVideo != null));

        // ---- Year / decade filters ----
        if (p.releaseYear != null) filters.add(e -> p.releaseYear.equals(e.album.releaseYear));
        if (p.decade != null) {
            filters.add(e -> e.album.releaseYear != null && p.decade.equals((e.album.releaseYear / 10) * 10));
        }

        // ---- Date range filters ----
        addDateRange(filters, "releaseDate", p.releaseDateFrom, p.releaseDateTo, e -> e.releaseDate);
        addDateRange(filters, "addedDate", p.addedDateFrom, p.addedDateTo, e -> e.addedDate);
        addDateRange(filters, "lastPlayedDate", p.lastPlayedDateFrom, p.lastPlayedDateTo, e -> e.lastPlayedDate);

        // ---- Rating filters (exact value takes precedence over range) ----
        if (p.rating != null) {
            if (p.rating == 0) {
                filters.add(e -> e.album.rating == null || e.album.rating == 0);
            } else {
                filters.add(e -> p.rating.equals(e.album.rating));
            }
        } else {
            if (p.ratingMin != null) filters.add(e -> e.album.rating != null && e.album.rating >= p.ratingMin);
            if (p.ratingMax != null) filters.add(e -> e.album.rating != null && e.album.rating <= p.ratingMax);
        }

        Predicate<Entry>[] all = filters.toArray(Predicate[]::new);
        return e -> {
            for (Predicate<Entry> f : all) {
                if (!f.test(e)) return false;
            }
            return true;
        };
    }

    private static void addDateRange(List<Predicate<Entry>> filters, String name, String from, String to,
                                     ToIntFunction<Entry> date) {
        // missing dates are NO_DATE (Integer.MIN_VALUE) and therefore never match
        if (from != null) {
            int f = parseParam(name + "From", from);
            filters.add(e -> date.applyAsInt(e) != NO_DATE && date.applyAsInt(e) >= f);
        }
        if (to != null) {
            int t = parseParam(name + "To", to);
            filters.add(e -> date.applyAsInt(e) != NO_DATE && date.applyAsInt(e) <= t);
        }
    }

    private static int parseParam(String name, String value) {
        try {
            return (int) LocalDate.parse(value.trim()).toEpochDay();
        } catch (DateTimeParseException e) {
            throw new BadRequestException("'" + name + "' must be a date in the form yyyy-MM-dd.");
        }
    }

    // -------------------------------------------------------------------------
    // Sorting
    // -------------------------------------------------------------------------

    private static Comparator<Album> buildComparator(String sortBy) {
        return switch (sortBy) {
            case "artist"         -> Comparator.comparing(a -> nullSafe(a.artist));
            case "albumArtist"    -> Comparator.comparing(a -> firstOf(a.albumArtist));
            case "title"          -> Comparator.comparing(a -> nullSafe(a.title));
            case "releaseYear"    -> Comparator.comparing(a -> nullSafeInt(a.releaseYear));
            case "releaseDate"    -> Comparator.comparing(a -> nullSafe(a.releaseDate));
            case "addedDate"      -> Comparator.comparing(a -> nullSafe(a.addedDate));
            case "lastPlayedDate" -> Comparator.comparing(a -> nullSafe(a.lastPlayedDate));
            case "country"        -> Comparator.comparing(a -> nullSafe(a.country));
            case "city"           -> Comparator.comparing(a -> nullSafe(a.city));
            case "rating"         -> Comparator.comparing(a -> nullSafeDouble(a.rating));
            case "popularity"     -> Comparator.comparing(a -> nullSafeInt(a.popularity));
            default               -> null;
        };
    }

    private static String nullSafe(String s)     { return s != null ? s : ""; }
    private static int    nullSafeInt(Integer i)  { return i != null ? i : 0; }
    private static double nullSafeDouble(Double d){ return d != null ? d : 0.0; }
    private static String firstOf(List<String> l) { return (l != null && !l.isEmpty()) ? l.get(0) : ""; }

    // -------------------------------------------------------------------------
    // Prepared values
    // -------------------------------------------------------------------------

    private Map<String, List<Entry>> index(Function<Entry, Set<String>> values) {
        Map<String, List<Entry>> index = new HashMap<>();
        for (Entry e : entries) {
            for (String value : values.apply(e)) {
                index.computeIfAbsent(value, k -> new ArrayList<>()).add(e);
            }
        }
        index.replaceAll((k, v) -> Collections.unmodifiableList(new ArrayList<>(v)));
        return index;
    }

    /**
     * Replaces repeated strings of an album (artist, country, genres, labels, ...) with one shared instance.
     * The database driver creates a new string for every value read.
     */
    private static void shareStrings(Album a, Map<String, String> pool) {
        a.artist = share(a.artist, pool);
        a.country = share(a.country, pool);
        a.city = share(a.city, pool);
        shareAll(a.albumArtist, pool);
        shareAll(a.genre, pool);
        shareAll(a.style, pool);
        shareAll(a.publisher, pool);
    }

    private static String share(String s, Map<String, String> pool) {
        return s == null ? null : pool.computeIfAbsent(s, k -> k);
    }

    private static void shareAll(List<String> values, Map<String, String> pool) {
        if (values != null) values.replaceAll(v -> share(v, pool));
    }

    private static Set<String> single(String value) {
        return value == null ? Set.of() : Set.of(value);
    }

    /** Lower-case, trimmed value as used for every comparison. */
    static String normalize(String s) {
        return s.trim().toLowerCase(Locale.ROOT);
    }

    /**
     * An album together with the values that filters compare against, computed once on load.
     */
    private static final int NO_DATE = Integer.MIN_VALUE;

    private static final class Entry {
        final Album album;
        final String searchText;
        final String artist;
        final String country;
        final String city;
        final Set<String> albumArtists;
        final Set<String> genres;
        final Set<String> styles;
        final Set<String> publishers;
        /** Epoch days, or {@link #NO_DATE}. */
        final int releaseDate;
        final int addedDate;
        final int lastPlayedDate;

        Entry(Album a, Map<String, String> pool) {
            this.album = a;
            this.searchText = searchTextOf(a);
            this.artist = normalizeOrNull(a.artist, pool);
            this.country = normalizeOrNull(a.country, pool);
            this.city = normalizeOrNull(a.city, pool);
            this.albumArtists = normalizeAll(a.albumArtist, pool);
            this.genres = normalizeAll(a.genre, pool);
            this.styles = normalizeAll(a.style, pool);
            this.publishers = normalizeAll(a.publisher, pool);
            this.releaseDate = parseDate(a.releaseDate);
            this.addedDate = parseDate(a.addedDate);
            this.lastPlayedDate = parseDate(a.lastPlayedDate);
        }

        /** All searchable fields joined by spaces, lower case. */
        private static String searchTextOf(Album a) {
            StringBuilder sb = new StringBuilder();
            append(sb, a.artist);
            append(sb, a.title);
            append(sb, a.country);
            append(sb, a.city);
            appendAll(sb, a.albumArtist);
            appendAll(sb, a.publisher);
            appendAll(sb, a.genre);
            appendAll(sb, a.style);
            return sb.toString().toLowerCase(Locale.ROOT);
        }

        private static void append(StringBuilder sb, String value) {
            if (value != null) sb.append(value).append(' ');
        }

        private static void appendAll(StringBuilder sb, List<String> values) {
            if (values != null && !values.isEmpty()) sb.append(String.join(" ", values)).append(' ');
        }

        private static String normalizeOrNull(String s, Map<String, String> pool) {
            return s == null ? null : share(normalize(s), pool);
        }

        private static Set<String> normalizeAll(List<String> values, Map<String, String> pool) {
            if (values == null || values.isEmpty()) return Set.of();
            Set<String> result = new LinkedHashSet<>();
            for (String v : values) {
                if (v != null) result.add(normalizeOrNull(v, pool));
            }
            return result.size() == 1 ? Set.of(result.iterator().next()) : Set.copyOf(result);
        }

        /**
         * Parses {@code yyyy-MM-dd} or a timestamp starting with it ({@code yyyy-MM-dd HH:mm:ss}).
         * Values that are not a complete date count as missing.
         */
        private static int parseDate(String value) {
            if (value == null || value.length() < 10) return NO_DATE;
            try {
                return (int) LocalDate.parse(value.substring(0, 10)).toEpochDay();
            } catch (DateTimeParseException e) {
                return NO_DATE;
            }
        }
    }
}
