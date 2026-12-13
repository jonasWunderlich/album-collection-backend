package com.hss.period;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.hss.common.CategoryCount;
import io.quarkus.runtime.annotations.RegisterForReflection;
import org.eclipse.microprofile.openapi.annotations.media.Schema;

import java.util.List;
import java.util.Map;

/**
 * A release year or decade (GET /year, GET /decade): computed by the backend from the album list,
 * plus the AI-written text from the {@code periodText} table.
 */
@RegisterForReflection
@JsonInclude(JsonInclude.Include.NON_NULL)
@Schema(name = "PeriodSummary")
public class PeriodSummary {
    @Schema(description = "Set for a year")
    public Integer year;
    @Schema(description = "First year of the decade, e.g. 1970; set for a year and a decade")
    public Integer decade;
    public Totals totals;
    @Schema(description = "Decade only: albums per year, share of the decade")
    public List<YearCount> years;
    @Schema(description = "All genres with number and share of the albums")
    public List<CategoryCount> genres;
    public List<CategoryCount> styles;
    @Schema(description = "Styles at least 1.5 times as frequent as in the whole collection (lift)")
    public List<CategoryCount> typicalStyles;
    @Schema(description = "Countries by code")
    public List<CategoryCount> countries;
    @Schema(description = "Cities by key \"<city>, <country>\" with name and country")
    public List<CategoryCount> cities;
    public List<CategoryCount> labels;
    @Schema(description = "Album artists (albumArtist, not artist)")
    public List<CategoryCount> artists;
    @Schema(description = "The most important albums: own rating and popularity")
    public List<Highlight> highlights;
    @Schema(description = "AI-written text per language, e.g. {\"de\": \"…\"}")
    public Map<String, String> text;
    public TextSource textSource;

    /** A copy that shares the lists (they are never changed after the summary is computed). */
    PeriodSummary copy() {
        PeriodSummary c = new PeriodSummary();
        c.year = year;
        c.decade = decade;
        c.totals = totals;
        c.years = years;
        c.genres = genres;
        c.styles = styles;
        c.typicalStyles = typicalStyles;
        c.countries = countries;
        c.cities = cities;
        c.labels = labels;
        c.artists = artists;
        c.highlights = highlights;
        c.text = text;
        c.textSource = textSource;
        return c;
    }

    @RegisterForReflection
    @JsonInclude(JsonInclude.Include.NON_NULL)
    @Schema(name = "PeriodTotals")
    public static class Totals {
        public int albums;
        @Schema(description = "Share of the whole collection (0..1)")
        public double share;
        public int artists;
        public int labels;
        public int countries;
        public int cities;
        @Schema(description = "Average own rating (1..10) of the rated albums")
        public Double myRating;
        @Schema(description = "Average popularity (0..100)")
        public Integer popularity;
        @Schema(description = "Decade only")
        public Integer firstYear;
        @Schema(description = "Decade only")
        public Integer lastYear;
    }

    @RegisterForReflection
    @Schema(name = "PeriodYearCount")
    public static class YearCount {
        public int year;
        public int albums;
        public double share;

        public YearCount(int year, int albums, double share) {
            this.year = year;
            this.albums = albums;
            this.share = share;
        }
    }

    @RegisterForReflection
    @JsonInclude(JsonInclude.Include.NON_NULL)
    @Schema(name = "PeriodHighlight")
    public static class Highlight {
        @Schema(description = "Album key for GET /albums/{year}/{stem}")
        public String key;
        public List<String> albumArtists;
        public String title;
        public Integer releaseYear;
        public Double myRating;
        public Integer popularity;
    }

    @RegisterForReflection
    @JsonInclude(JsonInclude.Include.NON_NULL)
    @Schema(name = "PeriodTextSource")
    public static class TextSource {
        @Schema(description = "ai")
        public String type;
        public String model;
        public String generatedAt;
    }
}
