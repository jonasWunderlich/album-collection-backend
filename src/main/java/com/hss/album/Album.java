package com.hss.album;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.List;

/**
 * Represents an album entry as stored in albums.json.
 */
@JsonIgnoreProperties(ignoreUnknown = true)
@JsonInclude(JsonInclude.Include.ALWAYS)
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

    public Boolean reissue;
    public Boolean fan;
    public Boolean favorite;
    public Boolean owned;
    public Boolean tino;
    public Boolean wire;
    public Boolean wishlist;
    public Boolean hidden;

    public String dateFirstRelease;
    public String urlAlbum;
    public String urlArtist;
    public String urlCover;
    public String urlVideo;
    public String urlWikipedia;
    public String thumbHash;
}
