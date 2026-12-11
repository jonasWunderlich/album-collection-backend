package com.hss.style;

import com.hss.common.CategoryCount;
import com.hss.common.Topic;
import com.hss.genre.Genre;
import io.quarkus.runtime.annotations.RegisterForReflection;
import org.eclipse.microprofile.openapi.annotations.media.Schema;

import java.util.List;

/** A style (row of the {@code style} table, formerly styles.json). */
@RegisterForReflection
@Schema(name = "Style")
public class Style extends Topic {
    public String name;
    public Long lastfmReach;
    public Long discogsReleases;
    public Genre.Origin origin;
    public List<String> parentGenres;
    public List<String> otherParentGenres;
    public List<String> subgenres;
    public List<String> otherSubgenres;
    public List<CategoryCount> genres;
    public List<CategoryCount> relatedStyles;
}
