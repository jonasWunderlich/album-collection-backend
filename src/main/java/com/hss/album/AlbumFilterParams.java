package com.hss.album;

import jakarta.ws.rs.DefaultValue;
import jakarta.ws.rs.QueryParam;
import org.eclipse.microprofile.openapi.annotations.parameters.Parameter;

/**
 * All query parameters accepted by GET /albums, bound directly by Quarkus REST ({@code @BeanParam}).
 * The field order is the parameter order in the OpenAPI document (and in the generated frontend client).
 */
public class AlbumFilterParams {

    // ---- Pagination ----
    @Parameter(description = "Page index (0-based)")
    @QueryParam("page") @DefaultValue("0")
    public int page = 0;

    @Parameter(description = "Page size (at most " + AlbumService.MAX_PAGE_SIZE + "; larger values are reduced to it)")
    @QueryParam("size") @DefaultValue("20")
    public int size = 20;

    // ---- Sorting ----
    @Parameter(description = "Sort field: artist | albumArtist | title | releaseYear | releaseDate | addedDate | lastPlayedDate | country | city | rating | popularity")
    @QueryParam("sortBy")
    public String sortBy;

    @Parameter(description = "Sort direction: asc | desc (default: asc)")
    @QueryParam("sortDir") @DefaultValue("asc")
    public String sortDir = "asc";

    // ---- String filters ----
    @Parameter(description = "Filter by text string (contains, case-insensitive)")
    @QueryParam("search")
    public String search;

    @Parameter(description = "Filter by artist name (exact match, case-insensitive)")
    @QueryParam("artist")
    public String artist;

    @Parameter(description = "Filter by album artist (exact match on an array element, case-insensitive)")
    @QueryParam("albumArtist")
    public String albumArtist;

    @Parameter(description = "Filter by album title (exact match, case-insensitive)")
    @QueryParam("title")
    public String title;

    @Parameter(description = "Filter by country (exact match, case-insensitive)")
    @QueryParam("country")
    public String country;

    @Parameter(description = "Filter by city (exact match, case-insensitive)")
    @QueryParam("city")
    public String city;

    @Parameter(description = "Filter by genre (exact match on an array element, case-insensitive)")
    @QueryParam("genre")
    public String genre;

    @Parameter(description = "Filter by style (exact match on an array element, case-insensitive)")
    @QueryParam("style")
    public String style;

    @Parameter(description = "Filter by publisher (exact match on an array element, case-insensitive)")
    @QueryParam("publisher")
    public String publisher;

    // ---- Boolean filters ----
    @Parameter(description = "Filter by reissue flag")
    @QueryParam("reissue")
    public Boolean reissue;

    @Parameter(description = "Filter by fan flag")
    @QueryParam("fan")
    public Boolean fan;

    @Parameter(description = "Filter by favorite flag")
    @QueryParam("favorite")
    public Boolean favorite;

    @Parameter(description = "Filter by owned flag")
    @QueryParam("owned")
    public Boolean owned;

    @Parameter(description = "Filter by tino flag")
    @QueryParam("tino")
    public Boolean tino;

    @Parameter(description = "Filter by wire flag")
    @QueryParam("wire")
    public Boolean wire;

    @Parameter(description = "Filter by wishlist flag")
    @QueryParam("wishlist")
    public Boolean wishlist;

    @Parameter(description = "Filter by hasVideo flag")
    @QueryParam("hasVideo")
    public Boolean hasVideo;

    // ---- Year filter ----
    @Parameter(description = "Filter by exact release year")
    @QueryParam("releaseYear")
    public Integer releaseYear;

    @Parameter(description = "Filter by decade of years")
    @QueryParam("decade")
    public Integer decade;

    // ---- Date range filters ----
    @Parameter(description = "Filter release date from (ISO yyyy-MM-dd, inclusive)")
    @QueryParam("releaseDateFrom")
    public String releaseDateFrom;

    @Parameter(description = "Filter release date to (ISO yyyy-MM-dd, inclusive)")
    @QueryParam("releaseDateTo")
    public String releaseDateTo;

    @Parameter(description = "Filter added date from (ISO yyyy-MM-dd, inclusive)")
    @QueryParam("addedDateFrom")
    public String addedDateFrom;

    @Parameter(description = "Filter added date to (ISO yyyy-MM-dd, inclusive)")
    @QueryParam("addedDateTo")
    public String addedDateTo;

    @Parameter(description = "Filter last played date from (ISO yyyy-MM-dd, inclusive)")
    @QueryParam("lastPlayedDateFrom")
    public String lastPlayedDateFrom;

    @Parameter(description = "Filter last played date to (ISO yyyy-MM-dd, inclusive)")
    @QueryParam("lastPlayedDateTo")
    public String lastPlayedDateTo;

    // ---- Rating filters ----
    @Parameter(description = "Filter by exact rating (takes precedence over ratingMin/Max)")
    @QueryParam("rating")
    public Double rating;

    @Parameter(description = "Filter by minimum rating (inclusive)")
    @QueryParam("ratingMin")
    public Double ratingMin;

    @Parameter(description = "Filter by maximum rating (inclusive)")
    @QueryParam("ratingMax")
    public Double ratingMax;
}
