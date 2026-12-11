package com.hss.country;

import com.hss.city.City;
import com.hss.common.CategoryCount;
import com.hss.common.Topic;
import io.quarkus.runtime.annotations.RegisterForReflection;
import org.eclipse.microprofile.openapi.annotations.media.Schema;

import java.util.List;

/** A country (row of the {@code country} table, formerly countries.json). */
@RegisterForReflection
@Schema(name = "Country")
public class Country extends Topic {
    @Schema(description = "Country as in the albums, e.g. UK or Germany (filter value)")
    public String code;
    @Schema(description = "ISO 3166-1 code, e.g. GB")
    public String iso;
    @Schema(description = "Name per language, e.g. {\"en\": \"Germany\", \"de\": \"Deutschland\"}")
    public Object name;
    public String flag;
    public Double lat;
    public Double lon;
    public City.Scene scene;
    public List<CategoryCount> genres;
    public List<CategoryCount> styles;
    public List<CategoryCount> typicalStyles;
    @Schema(description = "[[south, west], [north, east]]")
    public List<List<Double>> bounds;
    @Schema(description = "Outline for the map (GeoJSON-like)")
    public Object outline;
    public String boundsSource;
}
