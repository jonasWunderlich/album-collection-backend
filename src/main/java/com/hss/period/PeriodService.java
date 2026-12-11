package com.hss.period;

import com.hss.album.Album;
import com.hss.album.AlbumService;
import com.hss.common.CategoryCount;
import com.hss.db.MusicDatabase;
import jakarta.inject.Inject;
import jakarta.inject.Singleton;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.TreeMap;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Summaries of release years and decades, computed from the album list in memory (formerly year.json /
 * decade.json of the crawler). A summary is computed on first request and kept, since the albums only change
 * with a new music.db (restart). The AI texts are read from the {@code periodText} table per request.
 */
@Singleton
public class PeriodService {

    /** Styles need at least this many albums in a period to count as typical. */
    static final int TYPICAL_MIN_ALBUMS = 3;
    /** A style is typical if its share is at least this many times its share in the whole collection. */
    static final double TYPICAL_LIFT = 1.5;

    private final MusicDatabase db;
    private final int total;
    private final Map<String, Integer> overallStyles = new HashMap<>();
    private final TreeMap<Integer, List<Album>> byYear = new TreeMap<>();
    private final TreeMap<Integer, List<Album>> byDecade = new TreeMap<>();
    private final Map<String, PeriodSummary> cache = new ConcurrentHashMap<>();

    @Inject
    public PeriodService(AlbumService albums, MusicDatabase db) {
        this(albums.all(), db);
    }

    PeriodService(List<Album> albums, MusicDatabase db) {
        this.db = db;
        this.total = albums.size();
        for (Album a : albums) {
            for (String style : distinct(a.style)) overallStyles.merge(style, 1, Integer::sum);
            Integer year = a.releaseYear;
            if (year == null || year <= 0) continue;
            byYear.computeIfAbsent(year, k -> new ArrayList<>()).add(a);
            byDecade.computeIfAbsent(year / 10 * 10, k -> new ArrayList<>()).add(a);
        }
    }

    /** Release years with albums, newest first. */
    public List<Integer> years() {
        return new ArrayList<>(byYear.descendingKeySet());
    }

    /** Decades with albums (first year, e.g. 1970), newest first. */
    public List<Integer> decades() {
        return new ArrayList<>(byDecade.descendingKeySet());
    }

    public Optional<PeriodSummary> year(int year) {
        List<Album> albums = byYear.get(year);
        if (albums == null) return Optional.empty();
        PeriodSummary summary = cache.computeIfAbsent("year:" + year, k -> {
            PeriodSummary s = summarize(albums, PeriodLimits.YEAR);
            s.year = year;
            s.decade = year / 10 * 10;
            return s;
        });
        return Optional.of(withText(summary, "year", year));
    }

    public Optional<PeriodSummary> decade(int decade) {
        List<Album> albums = byDecade.get(decade);
        if (albums == null) return Optional.empty();
        PeriodSummary summary = cache.computeIfAbsent("decade:" + decade, k -> {
            PeriodSummary s = summarize(albums, PeriodLimits.DECADE);
            s.decade = decade;
            TreeMap<Integer, Integer> perYear = new TreeMap<>();
            for (Album a : albums) perYear.merge(a.releaseYear, 1, Integer::sum);
            s.totals.firstYear = perYear.firstKey();
            s.totals.lastYear = perYear.lastKey();
            s.years = new ArrayList<>();
            perYear.forEach((y, n) -> s.years.add(new PeriodSummary.YearCount(y, n, round((double) n / albums.size(), 3))));
            return s;
        });
        return Optional.of(withText(summary, "decade", decade));
    }

    // -------------------------------------------------------------------------
    // Computation (same rules as the crawler's former export/periods.py)
    // -------------------------------------------------------------------------

    PeriodSummary summarize(List<Album> albums, PeriodLimits limits) {
        int n = albums.size();
        Map<String, Integer> genres = new LinkedHashMap<>();
        Map<String, Integer> styles = new LinkedHashMap<>();
        Map<String, Integer> countries = new LinkedHashMap<>();
        Map<String, Integer> cities = new LinkedHashMap<>();
        Map<String, Integer> labels = new LinkedHashMap<>();
        Map<String, Integer> artists = new LinkedHashMap<>();
        List<Double> ratings = new ArrayList<>();
        List<Integer> popularity = new ArrayList<>();

        for (Album a : albums) {
            count(genres, distinct(a.genre));
            count(styles, distinct(a.style));
            List<String> albumCountries = splitCountry(a.country);
            count(countries, new LinkedHashSet<>(albumCountries));
            if (a.city != null && !a.city.isBlank()) {
                String country = albumCountries.isEmpty() ? "" : albumCountries.get(0);
                String city = a.city.trim();
                cities.merge(country.isEmpty() ? city : city + ", " + country, 1, Integer::sum);
            }
            for (String label : names(a.publisher)) labels.merge(label, 1, Integer::sum);
            for (String artist : albumArtists(a)) artists.merge(artist, 1, Integer::sum);
            Double rating = rating(a);
            if (rating != null) ratings.add(rating);
            if (a.popularity != null) popularity.add(a.popularity);
        }

        PeriodSummary s = new PeriodSummary();
        s.totals = new PeriodSummary.Totals();
        s.totals.albums = n;
        s.totals.share = total > 0 ? round((double) n / total, 4) : 0;
        s.totals.artists = artists.size();
        s.totals.labels = labels.size();
        s.totals.countries = countries.size();
        s.totals.cities = cities.size();
        s.totals.myRating = ratings.isEmpty() ? null : round(ratings.stream().mapToDouble(d -> d).average().orElse(0), 1);
        s.totals.popularity = popularity.isEmpty() ? null
                : (int) Math.round(popularity.stream().mapToInt(i -> i).average().orElse(0));

        s.genres = weighted(genres, n, 0, "name");
        s.styles = weighted(styles, n, limits.styles(), "name");
        s.typicalStyles = typical(styles, n, limits.typicalStyles());
        s.countries = weighted(countries, n, limits.countries(), "code");
        s.cities = weighted(cities, n, limits.cities(), "key");
        for (CategoryCount c : s.cities) {
            int comma = c.key.lastIndexOf(", ");
            c.name = comma > 0 ? c.key.substring(0, comma) : c.key;
            c.country = comma > 0 ? c.key.substring(comma + 2) : "";
        }
        s.labels = weighted(labels, n, limits.labels(), "name");
        s.artists = weighted(artists, n, limits.artists(), "name");
        s.highlights = highlights(albums, limits.highlights());
        return s;
    }

    private PeriodSummary withText(PeriodSummary summary, String kind, int period) {
        Map<String, String> texts = new LinkedHashMap<>();
        PeriodSummary.TextSource[] source = new PeriodSummary.TextSource[1];
        if (db != null) {
            db.query("SELECT lang, text, source, model, generatedAt FROM periodText WHERE kind = ? AND period = ? "
                            + "ORDER BY CASE lang WHEN 'de' THEN 0 ELSE 1 END, lang",
                    String[].class, rs -> {
                        String lang = rs.getString(1);
                        String text = rs.getString(2);
                        if (text != null && !text.isBlank()) {
                            texts.put(lang, text);
                            if (source[0] == null) {
                                PeriodSummary.TextSource ts = new PeriodSummary.TextSource();
                                ts.type = rs.getString(3);
                                ts.model = rs.getString(4);
                                ts.generatedAt = rs.getString(5);
                                source[0] = ts;
                            }
                        }
                        return lang;
                    }, kind, period);
        }
        if (texts.isEmpty()) return summary;
        PeriodSummary copy = shallowCopy(summary);
        copy.text = texts;
        copy.textSource = source[0];
        return copy;
    }

    private static PeriodSummary shallowCopy(PeriodSummary s) {
        PeriodSummary c = new PeriodSummary();
        c.year = s.year;
        c.decade = s.decade;
        c.totals = s.totals;
        c.years = s.years;
        c.genres = s.genres;
        c.styles = s.styles;
        c.typicalStyles = s.typicalStyles;
        c.countries = s.countries;
        c.cities = s.cities;
        c.labels = s.labels;
        c.artists = s.artists;
        c.highlights = s.highlights;
        return c;
    }

    /** Most frequent first (ties: first seen first), with share of n rounded to 3 digits; limit 0 = all. */
    static List<CategoryCount> weighted(Map<String, Integer> counts, int n, int limit, String field) {
        if (n == 0) return List.of();
        List<Map.Entry<String, Integer>> entries = new ArrayList<>(counts.entrySet());
        entries.sort(Map.Entry.<String, Integer>comparingByValue().reversed()); // stable: ties keep insertion order
        List<CategoryCount> result = new ArrayList<>();
        for (Map.Entry<String, Integer> e : entries) {
            if (limit > 0 && result.size() >= limit) break;
            result.add(CategoryCount.named(field, e.getKey(), e.getValue(), round((double) e.getValue() / n, 3)));
        }
        return result;
    }

    private List<CategoryCount> typical(Map<String, Integer> styles, int n, int limit) {
        List<CategoryCount> result = new ArrayList<>();
        styles.forEach((name, count) -> {
            Integer overall = overallStyles.get(name);
            if (count < TYPICAL_MIN_ALBUMS || overall == null || overall == 0) return;
            double lift = ((double) count / n) / ((double) overall / total);
            if (lift >= TYPICAL_LIFT) {
                CategoryCount c = new CategoryCount();
                c.name = name;
                c.albums = count;
                c.lift = round(lift, 1);
                result.add(c);
            }
        });
        result.sort(Comparator.comparingDouble((CategoryCount c) -> -c.lift).thenComparingInt(c -> -c.albums));
        return limit > 0 && result.size() > limit ? new ArrayList<>(result.subList(0, limit)) : result;
    }

    /** Albums that stand for the period: own rating (x10) and popularity averaged, +5 for favorites. */
    private static List<PeriodSummary.Highlight> highlights(List<Album> albums, int limit) {
        List<Album> ordered = new ArrayList<>(albums);
        ordered.sort(Comparator.comparingDouble((Album a) -> -score(a))
                .thenComparing(a -> a.title == null ? "" : a.title));
        List<PeriodSummary.Highlight> result = new ArrayList<>();
        for (Album a : ordered) {
            if (limit > 0 && result.size() >= limit) break;
            PeriodSummary.Highlight h = new PeriodSummary.Highlight();
            h.key = a.key;
            h.albumArtists = albumArtists(a);
            h.title = a.title == null ? "" : a.title;
            h.releaseYear = a.releaseYear;
            h.myRating = rating(a);
            h.popularity = a.popularity;
            result.add(h);
        }
        return result;
    }

    static double score(Album a) {
        double sum = 0;
        int values = 0;
        Double rating = rating(a);
        if (rating != null) {
            sum += rating * 10;
            values++;
        }
        if (a.popularity != null) {
            sum += a.popularity;
            values++;
        }
        double score = values > 0 ? sum / values : 0;
        return score + (Boolean.TRUE.equals(a.favorite) ? 5 : 0);
    }

    private static Double rating(Album a) {
        return a.rating != null && a.rating > 0 ? a.rating : null;
    }

    private static List<String> albumArtists(Album a) {
        List<String> names = names(a.albumArtist);
        if (!names.isEmpty()) return names;
        return a.artist == null || a.artist.isBlank() ? List.of() : List.of(a.artist.trim());
    }

    private static List<String> names(List<String> values) {
        List<String> result = new ArrayList<>();
        if (values != null) {
            for (String v : values) {
                if (v != null && !v.isBlank()) result.add(v.trim());
            }
        }
        return result;
    }

    private static Set<String> distinct(List<String> values) {
        return new LinkedHashSet<>(names(values));
    }

    private static List<String> splitCountry(String country) {
        List<String> result = new ArrayList<>();
        if (country != null) {
            for (String part : country.split(",")) {
                if (!part.isBlank()) result.add(part.trim());
            }
        }
        return result;
    }

    private static void count(Map<String, Integer> counts, Collection<String> values) {
        for (String v : values) counts.merge(v, 1, Integer::sum);
    }

    private static double round(double value, int digits) {
        double factor = Math.pow(10, digits);
        return Math.round(value * factor) / factor;
    }
}
