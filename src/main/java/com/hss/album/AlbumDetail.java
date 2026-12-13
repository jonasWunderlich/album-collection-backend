package com.hss.album;

import com.fasterxml.jackson.annotation.JsonInclude;
import io.quarkus.runtime.annotations.RegisterForReflection;
import org.eclipse.microprofile.openapi.annotations.media.Schema;

import java.util.List;

/**
 * One album with all details (GET /albums/{year}/{stem}): every column of its row in the {@code album} table.
 * All details are optional; which ones are filled depends on the crawler's export configuration.
 */
@RegisterForReflection
@JsonInclude(JsonInclude.Include.NON_NULL)
@Schema(name = "AlbumDetail")
public class AlbumDetail extends Album {

    public String releaseDateSource;
    public String video;
    public String discogs_artist_id;
    public String discogs_release_id;

    // ---- Album details ----
    @Schema(description = "Album, EP, Single, Compilation, Live, Soundtrack, …")
    public String type;
    @Schema(description = "Country of the listed pressing, e.g. US, UK, Europe")
    public String releaseCountry;
    public List<Track> tracks;
    @Schema(description = "Credits from Discogs (name + role)")
    public List<Credit> credits;
    @Schema(description = "Credits from Bandcamp as free text, multi-line")
    public String bandcampCredits;
    @Schema(description = "Notes on the pressing (Discogs), multi-line")
    public String notes;
    public List<Video> videos;
    public List<com.hss.common.Link> links;
    public List<WikipediaArticle> wikipedia;
    public List<Review> reviews;
    public Bandcamp bandcamp;
    public List<String> secondaryTypes;
    public List<LabelRelease> labels;
    public String format;
    public List<String> bandcampTags;
    public List<Credit> companies;
    public List<NamedCount> musicbrainzGenres;
    public String annotation;

    @RegisterForReflection
    @JsonInclude(JsonInclude.Include.NON_NULL)
    @Schema(name = "Track")
    public static class Track {
        @Schema(description = "A1, B2 on vinyl, otherwise 1, 2, …")
        public String position;
        public String title;
        @Schema(description = "As text, e.g. 2:21; may be empty")
        public String duration;
        public List<Credit> credits;
    }

    @RegisterForReflection
    @JsonInclude(JsonInclude.Include.NON_NULL)
    @Schema(name = "Credit")
    public static class Credit {
        public String name;
        public String role;
    }

    @RegisterForReflection
    @JsonInclude(JsonInclude.Include.NON_NULL)
    @Schema(name = "Video")
    public static class Video {
        public String url;
        public String title;
        @Schema(description = "Seconds")
        public Integer duration;
    }

    @RegisterForReflection
    @JsonInclude(JsonInclude.Include.NON_NULL)
    @Schema(name = "WikipediaArticle")
    public static class WikipediaArticle {
        public String lang;
        public String title;
        public String url;
        @Schema(description = "Introduction")
        public String summary;
        @Schema(description = "Whole article (can be large)")
        public String text;
        public String license;
    }

    @RegisterForReflection
    @JsonInclude(JsonInclude.Include.NON_NULL)
    @Schema(name = "Review")
    public static class Review {
        public String source;
        public String url;
        public String title;
        public String author;
        public String date;
        public String rating;
        public String ratingMax;
        @Schema(description = "Third-party text: shorten on the public page and link to url")
        public String text;
        public String license;
    }

    @RegisterForReflection
    @JsonInclude(JsonInclude.Include.NON_NULL)
    @Schema(name = "Bandcamp")
    public static class Bandcamp {
        public String about;
        @Schema(description = "Numeric Bandcamp album id, for the embedded player (EmbeddedPlayer/album=…)")
        public Long albumId;
        @Schema(description = "Numeric Bandcamp track id, for single-track releases (EmbeddedPlayer/track=…)")
        public Long trackId;
    }

    @RegisterForReflection
    @JsonInclude(JsonInclude.Include.NON_NULL)
    @Schema(name = "LabelRelease")
    public static class LabelRelease {
        public String name;
        public String catno;
    }

    @RegisterForReflection
    @JsonInclude(JsonInclude.Include.NON_NULL)
    @Schema(name = "NamedCount")
    public static class NamedCount {
        public String name;
        public Integer count;
    }
}
