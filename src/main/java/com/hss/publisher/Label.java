package com.hss.publisher;

import com.hss.artist.Artist;
import com.hss.common.AboutText;
import com.hss.common.DbRecord;
import com.hss.common.Link;
import io.quarkus.runtime.annotations.RegisterForReflection;
import org.eclipse.microprofile.openapi.annotations.media.Schema;

import java.util.List;

/** A label (row of the {@code label} table, formerly publisher.json). */
@RegisterForReflection
@Schema(name = "Publisher")
public class Label extends DbRecord {
    public String name;
    public Long discogsId;
    public String type;
    public String disambiguation;
    public String labelCode;
    @Schema(description = "Short description: text, or per language")
    public Object description;
    public String country;
    public String area;
    public Artist.CityRef city;
    public String founded;
    public String dissolved;
    public String parentLabel;
    @Schema(description = "Sublabels by name")
    public List<String> sublabels;
    public List<String> genres;
    public List<String> styles;
    public List<String> tags;
    public List<String> aliases;
    public String website;
    public String bandcamp;
    public List<Link> links;
    public List<AboutText> about;
    public String image;
    public String imageUrl;
    public String firstYear;
    public String lastYear;
    public Double myRating;
    public Integer myRatedAlbums;
    public Double communityRating;
    public Integer communityVotes;
}
