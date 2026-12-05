package com.hss.style;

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
 * REST resource for style details.
 */
@Path("/style")
@Produces(MediaType.APPLICATION_JSON)
@Tag(name = "Style", description = "Details about styles")
public class StyleResource {

    @Inject
    StyleService styleService;

    @GET
    @Operation(
            summary = "Get style details",
            description = "Returns the details of a style from styles.json. " +
                    "One of 'name' or 'key' must be given; 'key' takes precedence if both are set." +
                    " A name that matches no entry is also tried as key."
    )
    @APIResponse(responseCode = "200", description = "Style entry from the JSON file (only the fields the frontend reads)",
            content = @Content(mediaType = MediaType.APPLICATION_JSON, schema = @Schema(type = SchemaType.OBJECT)))
    @APIResponse(responseCode = "400", description = "None of 'name' or 'key' given")
    @APIResponse(responseCode = "404", description = "Style not found")
    public ObjectNode getStyle(
            @Parameter(description = "Style name (exact match, case-insensitive), e.g. Post Rock")
            @QueryParam("name") String name,

            @Parameter(description = "Style key (exact match, case-insensitive), e.g. Post Rock")
            @QueryParam("key") String key
    ) {
        if (isBlank(name) && isBlank(key)) {
            throw new BadRequestException("One of 'name' or 'key' must be provided.");
        }
        return styleService.find(name, key)
                .orElseThrow(() -> new NotFoundException("Style not found."));
    }

    private static boolean isBlank(String s) {
        return s == null || s.isBlank();
    }
}
