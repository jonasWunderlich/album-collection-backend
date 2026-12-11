package com.hss.common;

import io.quarkus.runtime.annotations.RegisterForReflection;
import org.eclipse.microprofile.openapi.annotations.media.Schema;

import java.util.List;
import java.util.Map;

/**
 * What genres, styles, countries and cities have in common: texts, links, image and what the collection says
 * about them (number of albums and artists, ratings, rankings).
 */
@RegisterForReflection
public abstract class Topic extends DbRecord {
    @Schema(description = "Short description: text, or per language, e.g. {\"de\": \"…\"}")
    public Object description;
    public List<AboutText> about;
    public List<Link> links;
    public String image;
    public String imageUrl;
    public String firstYear;
    public String lastYear;
    public Integer albums;
    public Integer artists;
    @Schema(description = "Average popularity of the albums, 0..100")
    public Integer popularity;
    @Schema(description = "Average own rating of the albums, 1..10")
    public Double myRating;
    @Schema(description = "Albums per decade, e.g. {\"1990s\": 26}")
    public Map<String, Integer> decades;
    public List<CategoryCount> topArtists;
    public List<CategoryCount> topLabels;
    public List<CategoryCount> countries;
    public List<CategoryCount> cities;
}
