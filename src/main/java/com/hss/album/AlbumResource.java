package com.hss.album;

import com.hss.common.PagedResponse;
import jakarta.inject.Inject;
import jakarta.ws.rs.*;
import jakarta.ws.rs.core.MediaType;
import org.eclipse.microprofile.openapi.annotations.Operation;
import org.eclipse.microprofile.openapi.annotations.media.Content;
import org.eclipse.microprofile.openapi.annotations.media.Schema;
import org.eclipse.microprofile.openapi.annotations.parameters.Parameter;
import org.eclipse.microprofile.openapi.annotations.responses.APIResponse;
import org.eclipse.microprofile.openapi.annotations.tags.Tag;

/**
 * REST resource for album queries.
 */
@Path("/albums")
@Produces(MediaType.APPLICATION_JSON)
@Tag(name = "Albums", description = "Operations on the album collection")
public class AlbumResource {

    @Inject
    AlbumService albumService;

    @Inject
    AlbumDetailService albumDetailService;

    @GET
    @Path("/{year}/{stem}")
    @Operation(
            summary = "Get album details",
            description = "Returns one album with all details (tracks, credits, links, Wikipedia, reviews, …). " +
                    "The address is the album's key <releaseYear>/<cover stem>, e.g. /albums/1979/germs--gi."
    )
    @APIResponse(responseCode = "200", description = "The album",
            content = @Content(mediaType = MediaType.APPLICATION_JSON, schema = @Schema(implementation = AlbumDetail.class)))
    @APIResponse(responseCode = "404", description = "No album with this key")
    public AlbumDetail getAlbum(
            @Parameter(description = "Release year as in the key, e.g. 1979") @PathParam("year") String year,
            @Parameter(description = "Cover stem as in the key, e.g. germs--gi") @PathParam("stem") String stem) {
        return albumDetailService.find(year + "/" + stem)
                .orElseThrow(() -> new NotFoundException("Album not found."));
    }

    @GET
    @Operation(
            summary = "Get albums",
            description = "Returns a paginated, filterable and sortable list of albums. " +
                    "Each album holds only the list fields; GET /albums/{year}/{stem} returns all details. Invalid parameters (negative page, malformed dates) return 400."
    )
    public PagedResponse<Album> getAlbums(

            // ---- Pagination ----
            @Parameter(description = "Page index (0-based)")
            @QueryParam("page") @DefaultValue("0") int page,

            @Parameter(description = "Page size (at most " + AlbumService.MAX_PAGE_SIZE + "; larger values are reduced to it)")
            @QueryParam("size") @DefaultValue("20") int size,

            // ---- Sorting ----
            @Parameter(description = "Sort field: artist | albumArtist | title | releaseYear | releaseDate | addedDate | lastPlayedDate | country | city | rating | popularity")
            @QueryParam("sortBy") String sortBy,

            @Parameter(description = "Sort direction: asc | desc (default: asc)")
            @QueryParam("sortDir") @DefaultValue("asc") String sortDir,

            // ---- String filters ----
            @Parameter(description = "Filter by text string (contains, case-insensitive)")
            @QueryParam("search") String search,

            @Parameter(description = "Filter by artist name (exact match, case-insensitive)")
            @QueryParam("artist") String artist,

            @Parameter(description = "Filter by album artist (exact match on an array element, case-insensitive)")
            @QueryParam("albumArtist") String albumArtist,

            @Parameter(description = "Filter by album title (exact match, case-insensitive)")
            @QueryParam("title") String title,

            @Parameter(description = "Filter by country (exact match, case-insensitive)")
            @QueryParam("country") String country,

            @Parameter(description = "Filter by city (exact match, case-insensitive)")
            @QueryParam("city") String city,

            @Parameter(description = "Filter by genre (exact match on an array element, case-insensitive)")
            @QueryParam("genre") String genre,

            @Parameter(description = "Filter by style (exact match on an array element, case-insensitive)")
            @QueryParam("style") String style,

            @Parameter(description = "Filter by publisher (exact match on an array element, case-insensitive)")
            @QueryParam("publisher") String publisher,

            // ---- Boolean filters ----
            @Parameter(description = "Filter by reissue flag")
            @QueryParam("reissue") Boolean reissue,

            @Parameter(description = "Filter by fan flag")
            @QueryParam("fan") Boolean fan,

            @Parameter(description = "Filter by favorite flag")
            @QueryParam("favorite") Boolean favorite,

            @Parameter(description = "Filter by owned flag")
            @QueryParam("owned") Boolean owned,

            @Parameter(description = "Filter by tino flag")
            @QueryParam("tino") Boolean tino,

            @Parameter(description = "Filter by wire flag")
            @QueryParam("wire") Boolean wire,

            @Parameter(description = "Filter by wishlist flag")
            @QueryParam("wishlist") Boolean wishlist,

            @Parameter(description = "Filter by hasVideo flag")
            @QueryParam("hasVideo") Boolean hasVideo,

            // ---- Year filter ----
            @Parameter(description = "Filter by exact release year")
            @QueryParam("releaseYear") Integer releaseYear,

            @Parameter(description = "Filter by decade of years")
            @QueryParam("decade") Integer decade,

            // ---- Date range filters ----
            @Parameter(description = "Filter release date from (ISO yyyy-MM-dd, inclusive)")
            @QueryParam("releaseDateFrom") String releaseDateFrom,

            @Parameter(description = "Filter release date to (ISO yyyy-MM-dd, inclusive)")
            @QueryParam("releaseDateTo") String releaseDateTo,

            @Parameter(description = "Filter added date from (ISO yyyy-MM-dd, inclusive)")
            @QueryParam("addedDateFrom") String addedDateFrom,

            @Parameter(description = "Filter added date to (ISO yyyy-MM-dd, inclusive)")
            @QueryParam("addedDateTo") String addedDateTo,

            @Parameter(description = "Filter last played date from (ISO yyyy-MM-dd, inclusive)")
            @QueryParam("lastPlayedDateFrom") String lastPlayedDateFrom,

            @Parameter(description = "Filter last played date to (ISO yyyy-MM-dd, inclusive)")
            @QueryParam("lastPlayedDateTo") String lastPlayedDateTo,

            // ---- Rating filters ----
            @Parameter(description = "Filter by exact rating (takes precedence over ratingMin/Max)")
            @QueryParam("rating") Double rating,

            @Parameter(description = "Filter by minimum rating (inclusive)")
            @QueryParam("ratingMin") Double ratingMin,

            @Parameter(description = "Filter by maximum rating (inclusive)")
            @QueryParam("ratingMax") Double ratingMax
    ) {
        AlbumFilterParams params = new AlbumFilterParams();
        params.page = page;
        params.size = size;
        params.sortBy = sortBy;
        params.sortDir = sortDir;
        params.search = search;
        params.artist = artist;
        params.albumArtist = albumArtist;
        params.title = title;
        params.country = country;
        params.city = city;
        params.genre = genre;
        params.style = style;
        params.publisher = publisher;
        params.hasVideo = hasVideo;
        params.reissue = reissue;
        params.fan = fan;
        params.favorite = favorite;
        params.owned = owned;
        params.tino = tino;
        params.wire = wire;
        params.wishlist = wishlist;
        params.decade = decade;
        params.releaseYear = releaseYear;
        params.releaseDateFrom = releaseDateFrom;
        params.releaseDateTo = releaseDateTo;
        params.addedDateFrom = addedDateFrom;
        params.addedDateTo = addedDateTo;
        params.lastPlayedDateFrom = lastPlayedDateFrom;
        params.lastPlayedDateTo = lastPlayedDateTo;
        params.rating = rating;
        params.ratingMin = ratingMin;
        params.ratingMax = ratingMax;

        return albumService.getAlbums(params);
    }
}
