package com.hss.publisher;

import com.fasterxml.jackson.databind.node.ObjectNode;
import jakarta.inject.Inject;
import jakarta.ws.rs.*;
import jakarta.ws.rs.core.MediaType;
import org.eclipse.microprofile.openapi.annotations.Operation;
import org.eclipse.microprofile.openapi.annotations.enums.SchemaType;
import org.eclipse.microprofile.openapi.annotations.media.Content;
import org.eclipse.microprofile.openapi.annotations.media.Schema;
import org.eclipse.microprofile.openapi.annotations.responses.APIResponse;
import org.eclipse.microprofile.openapi.annotations.parameters.Parameter;
import org.eclipse.microprofile.openapi.annotations.tags.Tag;

/**
 * REST resource for publisher (label) details.
 */
@Path("/publisher")
@Produces(MediaType.APPLICATION_JSON)
@Tag(name = "Publisher", description = "Details about publishers (labels)")
public class PublisherResource {

    @Inject
    PublisherService publisherService;

    @GET
    @Operation(
            summary = "Get publisher details",
            description = "Returns the details of a publisher (label) from publisher.json. " +
                    "Either 'name' or 'discogsId' must be given; 'discogsId' takes precedence if both are set."
    )
    @APIResponse(responseCode = "200", description = "Publisher entry from the JSON file (only the fields the frontend reads)",
            content = @Content(mediaType = MediaType.APPLICATION_JSON, schema = @Schema(type = SchemaType.OBJECT)))
    @APIResponse(responseCode = "400", description = "Neither 'name' nor 'discogsId' given")
    @APIResponse(responseCode = "404", description = "Publisher not found")
    public ObjectNode getPublisher(
            @Parameter(description = "Publisher name (exact match, case-insensitive)")
            @QueryParam("name") String name,

            @Parameter(description = "Discogs id of the publisher")
            @QueryParam("discogsId") String discogsId
    ) {
        if ((name == null || name.isBlank()) && (discogsId == null || discogsId.isBlank())) {
            throw new BadRequestException("Either 'name' or 'discogsId' must be provided.");
        }
        return publisherService.find(name, discogsId)
                .orElseThrow(() -> new NotFoundException("Publisher not found."));
    }
}
