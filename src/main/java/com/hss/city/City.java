package com.hss.city;

import com.hss.common.CategoryCount;
import com.hss.common.Topic;
import io.quarkus.runtime.annotations.RegisterForReflection;
import org.eclipse.microprofile.openapi.annotations.media.Schema;

import java.util.List;

/** A city (row of the {@code city} table, formerly cities.json). */
@RegisterForReflection
@Schema(name = "City")
public class City extends Topic {
    @Schema(description = "\"<city>, <country>\", e.g. Manchester, UK")
    public String key;
    public String name;
    @Schema(description = "Country as in the albums (where the artists come from; the city need not lie in it)")
    public String country;
    public String countryIso;
    public String state;
    @Schema(description = "Region: text, or per language")
    public Object region;
    public Double lat;
    public Double lon;
    public Double share;
    public Scene scene;
    public List<Venue> venues;
    public List<CategoryCount> genres;
    public List<CategoryCount> styles;
    public List<CategoryCount> typicalStyles;
    @Schema(description = "[[south, west], [north, east]]")
    public List<List<Double>> bounds;
    public Object outline;
    public String boundsSource;
    @Schema(description = "Raw values from the sources")
    public Object raw;

    /** People, bands, labels, genres and venues of a music scene (from Wikidata). */
    @RegisterForReflection
    @Schema(name = "Scene")
    public static class Scene {
        public List<SceneEntry> artists;
        public List<SceneEntry> labels;
        public List<SceneEntry> genres;
        public List<SceneEntry> venues;
    }

    @RegisterForReflection
    @Schema(name = "SceneEntry")
    public static class SceneEntry {
        public String name;
        public String nameDe;
        public String wikidata;
    }

    /** A music venue of a city (OpenStreetMap). */
    @RegisterForReflection
    @Schema(name = "Venue")
    public static class Venue {
        public String name;
        public String nameDe;
        public Double lat;
        public Double lon;
        @Schema(description = "Year as text, empty when unknown")
        public String opened;
        public String closed;
        @Schema(description = "Closed or no longer used as a venue")
        public Boolean historic;
        @Schema(description = "Venue, Club, Theatre, Concert hall, …")
        public String type;
        public String wikidata;
    }
}
