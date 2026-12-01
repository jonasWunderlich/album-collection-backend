package com.hss.artist;

import com.fasterxml.jackson.databind.node.ObjectNode;
import jakarta.inject.Inject;
import jakarta.ws.rs.*;
import jakarta.ws.rs.core.MediaType;
import org.eclipse.microprofile.openapi.annotations.Operation;
import org.eclipse.microprofile.openapi.annotations.parameters.Parameter;
import org.eclipse.microprofile.openapi.annotations.tags.Tag;

/**
 * REST resource for album artist details.
 */
@Path("/albumArtist")
@Produces(MediaType.APPLICATION_JSON)
@Tag(name = "AlbumArtist", description = "Details about album artists")
public class AlbumArtistResource {

    @Inject
    AlbumArtistService albumArtistService;

    @GET
    @Operation(
            summary = "Get album artist details",
            description = "Returns the details of an album artist from albumArtists.json. " +
                    "Either 'name' or 'discogsId' must be given; 'discogsId' takes precedence if both are set."
    )
    public ObjectNode getAlbumArtist(
            @Parameter(description = "Album artist name (exact match, case-insensitive)")
            @QueryParam("name") String name,

            @Parameter(description = "Discogs id of the album artist")
            @QueryParam("discogsId") String discogsId
    ) {
        if ((name == null || name.isBlank()) && (discogsId == null || discogsId.isBlank())) {
            throw new BadRequestException("Either 'name' or 'discogsId' must be provided.");
        }
        return albumArtistService.find(name, discogsId)
                .orElseThrow(() -> new NotFoundException("Album artist not found."));
    }
}
