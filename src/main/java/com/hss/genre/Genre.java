package com.hss.genre;

import com.hss.common.CategoryCount;
import com.hss.common.Topic;
import io.quarkus.runtime.annotations.RegisterForReflection;
import org.eclipse.microprofile.openapi.annotations.media.Schema;

import java.util.List;

/** A genre (row of the {@code genre} table, formerly genres.json). */
@RegisterForReflection
@Schema(name = "Genre")
public class Genre extends Topic {
    public String name;
    public Long lastfmReach;
    public Long discogsReleases;
    public Origin origin;
    public List<String> parentGenres;
    @Schema(description = "Parent genres outside the collection, as plain text")
    public List<String> otherParentGenres;
    public List<String> subgenres;
    @Schema(description = "Subgenres outside the collection, as plain text")
    public List<String> otherSubgenres;
    public List<CategoryCount> styles;
    public List<CategoryCount> typicalStyles;

    /** Where and when a genre or style came up. */
    @RegisterForReflection
    @Schema(name = "Origin")
    public static class Origin {
        public String year;
        public List<String> countries;
    }
}
