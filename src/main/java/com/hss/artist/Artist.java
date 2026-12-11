package com.hss.artist;

import com.hss.common.AboutText;
import com.hss.common.DbRecord;
import com.hss.common.Link;
import io.quarkus.runtime.annotations.RegisterForReflection;
import org.eclipse.microprofile.openapi.annotations.media.Schema;

import java.util.List;

/** An album artist (row of the {@code artist} table, formerly albumArtists.json). */
@RegisterForReflection
@Schema(name = "AlbumArtist")
public class Artist extends DbRecord {
    public String name;
    public Long discogsId;
    @Schema(description = "Person, Group, …")
    public String type;
    public String disambiguation;
    @Schema(description = "Short description: text, or per language, e.g. {\"en\": \"British rock band\", \"de\": \"englische Rockband\"}")
    public Object description;
    public String realname;
    @Schema(description = "Members by name")
    public List<String> members;
    @Schema(description = "Groups the artist belongs to, by name")
    public List<String> memberOf;
    @Schema(description = "Country code, e.g. GB")
    public String country;
    @Schema(description = "Country or region in words, e.g. United Kingdom")
    public String area;
    public String foundedIn;
    public CityRef city;
    public String founded;
    public String dissolved;
    public String born;
    public String died;
    public List<String> genres;
    public List<String> styles;
    public List<String> tags;
    public List<String> aliases;
    public String website;
    public String bandcamp;
    public List<Link> links;
    @Schema(description = "Longer texts (Wikipedia, Discogs, …) with their source")
    public List<AboutText> about;
    public String image;
    public String imageUrl;
    public Double myRating;
    public Integer myRatedAlbums;
    public Double communityRating;
    public Integer communityVotes;
    public Integer albums;

    /** The artist's city with coordinates. */
    @RegisterForReflection
    @Schema(name = "CityRef")
    public static class CityRef {
        public String name;
        @Schema(description = "City key \"<city>, <country>\" (link to GET /city?key=…)")
        public String key;
        public Double lat;
        public Double lon;
    }
}
