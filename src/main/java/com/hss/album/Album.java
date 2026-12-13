package com.hss.album;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.hss.common.DbRecord;
import io.quarkus.runtime.annotations.RegisterForReflection;
import org.eclipse.microprofile.openapi.annotations.media.Schema;

import java.util.List;

/**
 * An album in the album list (GET /albums): the list columns of the {@code album} table, kept in memory.
 * The details of one album come from GET /albums/{year}/{stem} ({@link AlbumDetail}).
 */
@RegisterForReflection
@JsonInclude(JsonInclude.Include.ALWAYS)
@Schema(name = "Album")
public class Album extends DbRecord {

    @Schema(description = "Unique address of the album: <releaseYear>/<cover stem>, e.g. 1979/germs--gi (cover: cover/1979/germs--gi.webp); used for GET /albums/{year}/{stem}")
    public String key;
    @Schema(description = "Album artists by name (link to GET /albumArtist?name=…)")
    public List<String> albumArtist;
    public String artist;
    public String title;
    public Integer releaseYear;
    public String releaseDate;
    public String firstReleaseDate;
    public String addedDate;
    public String lastPlayedDate;
    @Schema(description = "Labels by name (link to GET /publisher?name=…)")
    public List<String> publisher;
    public List<String> genre;
    public List<String> style;
    @Schema(description = "Country code as in the collection, e.g. UK (link to GET /country?key=…)")
    public String country;
    @Schema(description = "City without state; with country it gives the city key \"<city>, <country>\"")
    public String city;
    @Schema(description = "State or region of the city, e.g. CA")
    public String state;
    @Schema(description = "Own rating 1..10")
    public Double rating;
    @Schema(description = "0..100")
    public Integer popularity;

    public Boolean reissue;
    public Boolean fan;
    public Boolean favorite;
    public Boolean owned;
    public Boolean tino;
    public Boolean wire;
    public Boolean wishlist;

    public String urlAlbum;
    public String urlArtist;
    public String urlCover;
    public String urlVideo;
    public String urlWikipedia;
    public String thumbHash;
}
