package com.hss.common;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * The fields of the data files that the frontend (album-collection-frontend) actually reads, per endpoint.
 * Everything else is dropped when a file is loaded (see {@link FieldFilter}).
 * <p>
 * When the frontend starts to show a new field, add it here, otherwise the backend never returns it.
 * Fields used for lookups ({@code name}, {@code key}, {@code code}, {@code iso}, {@code discogsId},
 * {@code year}, {@code decade}) are always kept.
 */
public final class FrontendFields {

    private FrontendFields() {
    }

    /** Fields of an entry in a ranking (top artists, labels, cities, ...). */
    private static final List<String> RANKING_ITEM = List.of("name", "code", "nameDe", "albums", "key", "lat", "lon");

    /** Texts, image and links of an artist, label, genre, style, city or country. */
    private static final List<String> TEXTS_AND_LINKS = List.of(
            "name", "description", "profile", "bio",
            "about.portal", "about.source", "about.lang", "about.url", "about.text", "about.license",
            "image", "imageUrl", "images.type", "images.uri", "images.url",
            "website", "bandcamp", "links.portal", "links.url");

    /** Fields shared by artists and labels (GET /albumArtist, /publisher). */
    private static final List<String> ENTITY = join(TEXTS_AND_LINKS, List.of(
            "discogsId", "type", "country", "area", "founded", "dissolved",
            "genres", "styles",
            "albums", "myRating", "myRatedAlbums", "communityRating", "communityVotes", "communityRatings"));

    /** GET /albumArtist (albumArtists.json). */
    public static final FieldFilter ALBUM_ARTIST = FieldFilter.of(join(ENTITY, List.of(
            "foundedIn", "born", "died", "members.name", "memberOf.name")));

    /** GET /publisher (publisher.json). */
    public static final FieldFilter PUBLISHER = FieldFilter.of(join(ENTITY, List.of(
            "labelCode", "parentLabel", "sublabels.name", "firstYear")));

    /** Fields shared by genres, styles, cities and countries. */
    private static final List<String> CATEGORY = join(TEXTS_AND_LINKS,
            List.of("key", "code", "iso", "flag", "origin", "region", "country", "lat", "lon",
                    "albums", "artists", "firstYear", "lastYear", "myRating", "popularity", "discogsReleases",
                    "decades"),
            ranking("genres", "styles", "relatedStyles", "typicalStyles", "parentGenres", "subgenres",
                    "topArtists", "topLabels", "countries", "cities", "scene.artists", "scene.labels"));

    /** GET /genre, /style, /country. */
    public static final FieldFilter GENRE = FieldFilter.of(CATEGORY);
    public static final FieldFilter STYLE = FieldFilter.of(CATEGORY);
    public static final FieldFilter COUNTRY = FieldFilter.of(CATEGORY);

    /** GET /city: additionally its area and its venues for the map. */
    public static final FieldFilter CITY = FieldFilter.of(join(CATEGORY, List.of(
            "bounds",
            "venues.name", "venues.nameDe", "venues.lat", "venues.lon",
            "venues.opened", "venues.closed", "venues.historic", "venues.type")));

    /** GET /year and /decade (year.json, decade.json). */
    private static final List<String> PERIOD = join(
            List.of("year", "decade",
                    "totals.albums", "totals.share", "totals.artists", "totals.labels", "totals.countries",
                    "totals.cities", "totals.myRating", "totals.popularity",
                    "highlights.artist", "highlights.title", "highlights.releaseYear", "highlights.myRating",
                    "text", "textSource.type", "textSource.model", "textSource.generatedAt",
                    "years.year", "years.albums"),
            ranking("genres", "styles", "typicalStyles", "countries", "cities", "labels", "artists"));
    public static final FieldFilter YEAR = FieldFilter.of(PERIOD);
    public static final FieldFilter DECADE = FieldFilter.of(PERIOD);

    /** GET /world (world.json). */
    public static final FieldFilter WORLD = FieldFilter.of(join(
            List.of("totals.albums", "totals.artists", "totals.labels", "totals.countries", "totals.cities",
                    "totals.firstYear", "totals.lastYear", "totals.myRating", "totals.decades",
                    "countries.code", "countries.name", "countries.albums"),
            ranking("cities", "genres", "styles", "labels", "artists")));

    // -------------------------------------------------------------------------

    private static List<String> ranking(String... fields) {
        List<String> result = new ArrayList<>();
        for (String field : fields) {
            for (String item : RANKING_ITEM) {
                result.add(field + "." + item);
            }
        }
        return result;
    }

    @SafeVarargs
    private static List<String> join(List<String>... lists) {
        List<String> result = new ArrayList<>();
        for (List<String> list : lists) {
            result.addAll(list);
        }
        return Collections.unmodifiableList(result);
    }
}
