package com.hss.city;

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
 * REST resource for city details.
 */
@Path("/city")
@Produces(MediaType.APPLICATION_JSON)
@Tag(name = "City", description = "Details about cities")
public class CityResource {

    @Inject
    CityService cityService;

    @GET
    @Operation(
            summary = "Get city details",
            description = "Returns the details of a city from cities.json. " +
                    "One of 'name' or 'key' must be given; 'key' takes precedence if both are set." +
                    " A name that matches no entry is also tried as key. City names can be ambiguous; use 'key' (e.g. \"Osaka, Japan\") to pick a specific city."
    )
    @APIResponse(responseCode = "200", description = "City entry from the JSON file (only the fields the frontend reads)",
            content = @Content(mediaType = MediaType.APPLICATION_JSON, schema = @Schema(type = SchemaType.OBJECT)))
    @APIResponse(responseCode = "400", description = "None of 'name' or 'key' given")
    @APIResponse(responseCode = "404", description = "City not found")
    public ObjectNode getCity(
            @Parameter(description = "City name (exact match, case-insensitive), e.g. Osaka")
            @QueryParam("name") String name,

            @Parameter(description = "City key (exact match, case-insensitive), e.g. Osaka, Japan")
            @QueryParam("key") String key
    ) {
        if (isBlank(name) && isBlank(key)) {
            throw new BadRequestException("One of 'name' or 'key' must be provided.");
        }
        return cityService.find(name, key)
                .orElseThrow(() -> new NotFoundException("City not found."));
    }

    private static boolean isBlank(String s) {
        return s == null || s.isBlank();
    }
}
