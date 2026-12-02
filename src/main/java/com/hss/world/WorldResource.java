package com.hss.world;

import jakarta.inject.Inject;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.NotFoundException;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import org.eclipse.microprofile.openapi.annotations.Operation;
import org.eclipse.microprofile.openapi.annotations.enums.SchemaType;
import org.eclipse.microprofile.openapi.annotations.media.Content;
import org.eclipse.microprofile.openapi.annotations.media.Schema;
import org.eclipse.microprofile.openapi.annotations.responses.APIResponse;
import org.eclipse.microprofile.openapi.annotations.tags.Tag;

/**
 * REST resource that returns the complete world.json.
 */
@Path("/world")
@Produces(MediaType.APPLICATION_JSON)
@Tag(name = "World", description = "World overview data")
public class WorldResource {

    @Inject
    WorldService worldService;

    @GET
    @Operation(
            summary = "Get world data",
            description = "Returns the complete world.json unchanged."
    )
    @APIResponse(responseCode = "200", description = "Complete content of world.json",
            content = @Content(mediaType = MediaType.APPLICATION_JSON, schema = @Schema(type = SchemaType.OBJECT)))
    @APIResponse(responseCode = "404", description = "world.json is not available")
    public Response getWorld() {
        byte[] content = worldService.content()
                .orElseThrow(() -> new NotFoundException("world.json not available."));
        return Response.ok(content, MediaType.APPLICATION_JSON_TYPE).build();
    }
}
