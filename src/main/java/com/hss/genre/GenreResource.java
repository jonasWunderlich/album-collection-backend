package com.hss.genre;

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
 * REST resource for genre details.
 */
@Path("/genre")
@Produces(MediaType.APPLICATION_JSON)
@Tag(name = "Genre", description = "Details about genres")
public class GenreResource {

    @Inject
    GenreService genreService;

    @GET
    @Operation(
            summary = "Get genre details",
            description = "Returns the details of a genre. " +
                    "One of 'name' or 'key' must be given; 'key' takes precedence if both are set." +
                    " A name that matches no entry is also tried as key."
    )
    @APIResponse(responseCode = "200", description = "Genre",
            content = @Content(mediaType = MediaType.APPLICATION_JSON, schema = @Schema(implementation = Genre.class)))
    @APIResponse(responseCode = "400", description = "None of 'name' or 'key' given")
    @APIResponse(responseCode = "404", description = "Genre not found")
    public Genre getGenre(
            @Parameter(description = "Genre name (exact match, case-insensitive), e.g. Rock")
            @QueryParam("name") String name,

            @Parameter(description = "Genre key (exact match, case-insensitive), e.g. Rock")
            @QueryParam("key") String key
    ) {
        if (isBlank(name) && isBlank(key)) {
            throw new BadRequestException("One of 'name' or 'key' must be provided.");
        }
        return genreService.find(name, key)
                .orElseThrow(() -> new NotFoundException("Genre not found."));
    }

    private static boolean isBlank(String s) {
        return s == null || s.isBlank();
    }
}
