package com.hss.common;

import com.fasterxml.jackson.annotation.JsonInclude;
import io.quarkus.runtime.annotations.RegisterForReflection;
import org.eclipse.microprofile.openapi.annotations.media.Schema;

/**
 * An entry of a ranking, e.g. a top artist, style or city with the number and share of albums.
 * Which of name / code / key is set depends on the list: countries use {@code code}, cities {@code key}.
 */
@RegisterForReflection
@JsonInclude(JsonInclude.Include.NON_NULL)
@Schema(name = "CategoryCount")
public class CategoryCount {
    public String name;
    @Schema(description = "Country lists: country code as in the albums, e.g. UK")
    public String code;
    @Schema(description = "City lists: \"<city>, <country>\", e.g. Manchester, UK")
    public String key;
    @Schema(description = "City lists: country of the city")
    public String country;
    public Integer albums;
    @Schema(description = "Share of the albums (0..1)")
    public Double share;
    @Schema(description = "typicalStyles: how much more often the style turns up here than in the whole collection")
    public Double lift;
    public Double lat;
    public Double lon;

    public CategoryCount() {
    }

    public static CategoryCount named(String field, String value, int albums, Double share) {
        CategoryCount c = new CategoryCount();
        switch (field) {
            case "code" -> c.code = value;
            case "key" -> c.key = value;
            default -> c.name = value;
        }
        c.albums = albums;
        c.share = share;
        return c;
    }
}
