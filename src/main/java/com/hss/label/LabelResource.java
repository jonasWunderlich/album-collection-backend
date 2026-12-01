package com.hss.label;

import com.fasterxml.jackson.databind.node.ObjectNode;
import jakarta.inject.Inject;
import jakarta.ws.rs.*;
import jakarta.ws.rs.core.MediaType;
import org.eclipse.microprofile.openapi.annotations.Operation;
import org.eclipse.microprofile.openapi.annotations.parameters.Parameter;
import org.eclipse.microprofile.openapi.annotations.tags.Tag;

/**
 * REST resource for label details.
 */
@Path("/label")
@Produces(MediaType.APPLICATION_JSON)
@Tag(name = "Label", description = "Details about labels")
public class LabelResource {

    @Inject
    LabelService labelService;

    @GET
    @Operation(
            summary = "Get label details",
            description = "Returns the details of a label from labels.json. " +
                    "Either 'name' or 'discogsId' must be given; 'discogsId' takes precedence if both are set."
    )
    public ObjectNode getLabel(
            @Parameter(description = "Label name (exact match, case-insensitive)")
            @QueryParam("name") String name,

            @Parameter(description = "Discogs id of the label")
            @QueryParam("discogsId") String discogsId
    ) {
        if ((name == null || name.isBlank()) && (discogsId == null || discogsId.isBlank())) {
            throw new BadRequestException("Either 'name' or 'discogsId' must be provided.");
        }
        return labelService.find(name, discogsId)
                .orElseThrow(() -> new NotFoundException("Label not found."));
    }
}
