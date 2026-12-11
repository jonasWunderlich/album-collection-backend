package com.hss.world;

import com.hss.common.CategoryCount;
import io.quarkus.runtime.annotations.RegisterForReflection;
import org.eclipse.microprofile.openapi.annotations.media.Schema;

import java.util.List;
import java.util.Map;

/**
 * The world overview (GET /world): content of {@code overview.content} for {@code name = 'world'}, returned
 * unchanged. This class only documents the shape for OpenAPI.
 */
@RegisterForReflection
@Schema(name = "World")
public class World {
    public Totals totals;
    public List<WorldCountry> countries;
    public List<CategoryCount> cities;
    public List<CategoryCount> genres;
    public List<CategoryCount> styles;
    public List<CategoryCount> labels;
    public List<CategoryCount> artists;

    /** Overall numbers of the collection. */
    @RegisterForReflection
    @Schema(name = "WorldTotals")
    public static class Totals {
        public Integer albums;
        public Integer artists;
        public Integer labels;
        public Integer countries;
        public Integer cities;
        public String firstYear;
        public String lastYear;
        public Double myRating;
        public Integer popularity;
        @Schema(description = "Albums per decade, e.g. {\"1990s\": 26}")
        public Map<String, Integer> decades;
    }

    /** A country on the globe: code is the filter value, name per language. */
    @RegisterForReflection
    @Schema(name = "WorldCountry")
    public static class WorldCountry {
        public String code;
        public String iso;
        @Schema(description = "Name per language, e.g. {\"en\": \"Germany\"}")
        public Object name;
        public Integer albums;
        public Integer artists;
        public Integer cities;
        public Double share;
        public Double lat;
        public Double lon;
        @Schema(description = "[[south, west], [north, east]]")
        public List<List<Double>> bounds;
    }
}
