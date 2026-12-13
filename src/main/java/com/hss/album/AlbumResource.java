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
    public PagedResponse<Album> getAlbums(@BeanParam AlbumFilterParams params) {
        return albumService.getAlbums(params);
    }
}
