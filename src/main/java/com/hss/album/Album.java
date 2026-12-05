package com.hss.album;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.List;

/**
 * Represents an album entry as stored in albums.json.
 * <p>
 * To keep responses small, empty values are left out when an album is serialized:
 * {@code null}, empty strings and empty lists are omitted, and the boolean flags are only
 * written when they are {@code true}. A missing field therefore means "not set" / {@code false}.
 */
@JsonIgnoreProperties(ignoreUnknown = true)
@JsonInclude(JsonInclude.Include.NON_EMPTY)
public class Album {

    public List<String> albumArtist;
    public String artist;
    public String title;
    public Integer releaseYear;
    public String releaseDate;
    public String addedDate;
    public String lastPlayedDate;
    public List<String> publisher;
    public List<String> genre;
    public List<String> style;
    public String country;
    public String city;
    public Double rating;
    public Double popularity;

    @JsonInclude(JsonInclude.Include.NON_DEFAULT)
    public Boolean reissue;
    @JsonInclude(JsonInclude.Include.NON_DEFAULT)
    public Boolean fan;
    @JsonInclude(JsonInclude.Include.NON_DEFAULT)
    public Boolean favorite;
    @JsonInclude(JsonInclude.Include.NON_DEFAULT)
    public Boolean owned;
    @JsonInclude(JsonInclude.Include.NON_DEFAULT)
    public Boolean tino;
    @JsonInclude(JsonInclude.Include.NON_DEFAULT)
    public Boolean wire;
    @JsonInclude(JsonInclude.Include.NON_DEFAULT)
    public Boolean wishlist;
    @JsonInclude(JsonInclude.Include.NON_DEFAULT)
    public Boolean hidden;

    public String dateFirstRelease;
    public String urlAlbum;
    public String urlArtist;
    public String urlCover;
    public String urlVideo;
    public String urlWikipedia;
    public String thumbHash;
}
