package com.hss.genre;

import com.fasterxml.jackson.databind.node.ObjectNode;
import jakarta.inject.Inject;
import jakarta.ws.rs.*;
import jakarta.ws.rs.core.MediaType;
import org.eclipse.microprofile.openapi.annotations.Operation;
import org.eclipse.microprofile.openapi.annotations.enums.SchemaType;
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
            description = "Returns the details of a genre from genres.json. " +
                    "One of 'name' or 'key' must be given; 'key' takes precedence if both are set." +
                    " A name that matches no entry is also tried as key."
    )
    @APIResponse(responseCode = "200", description = "Genre entry from the JSON file (only the fields the frontend reads)",
            content = @Content(mediaType = MediaType.APPLICATION_JSON, schema = @Schema(type = SchemaType.OBJECT)))
    @APIResponse(responseCode = "400", description = "None of 'name' or 'key' given")
    @APIResponse(responseCode = "404", description = "Genre not found")
    public ObjectNode getGenre(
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
