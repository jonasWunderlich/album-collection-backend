package com.hss.decade;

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
 * REST resource for decade details.
 */
@Path("/decade")
@Produces(MediaType.APPLICATION_JSON)
@Tag(name = "Decade", description = "Details about decades")
public class DecadeResource {

    @Inject
    DecadeService decadeService;

    @GET
    @Operation(
            summary = "Get decade details",
            description = "Returns the entry of decade.json whose 'decade' field matches the given value."
    )
    @APIResponse(responseCode = "200", description = "Decade entry from the JSON file (only the fields the frontend reads)",
            content = @Content(mediaType = MediaType.APPLICATION_JSON, schema = @Schema(type = SchemaType.OBJECT)))
    @APIResponse(responseCode = "400", description = "'decade' not given")
    @APIResponse(responseCode = "404", description = "Decade not found")
    public ObjectNode getDecade(
            @Parameter(description = "First year of the decade, e.g. 1980 (1980s also works)", example = "1980")
            @QueryParam("decade") String decade
    ) {
        if (decade == null || decade.isBlank()) {
            throw new BadRequestException("'decade' must be provided.");
        }
        return decadeService.findDecade(decade)
                .orElseThrow(() -> new NotFoundException("Decade not found."));
    }
}
