package com.hss.country;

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
 * REST resource for country details.
 */
@Path("/country")
@Produces(MediaType.APPLICATION_JSON)
@Tag(name = "Country", description = "Details about countries")
public class CountryResource {

    @Inject
    CountryService countryService;

    @GET
    @Operation(
            summary = "Get country details",
            description = "Returns the details of a country from countries.json. " +
                    "One of 'name', 'key' or 'iso' must be given; precedence: iso, key, name." +
                    " A name that matches no entry is also tried as key."
    )
    @APIResponse(responseCode = "200", description = "Country entry from the JSON file (only the fields the frontend reads)",
            content = @Content(mediaType = MediaType.APPLICATION_JSON, schema = @Schema(type = SchemaType.OBJECT)))
    @APIResponse(responseCode = "400", description = "None of 'name', 'key' or 'iso' given")
    @APIResponse(responseCode = "404", description = "Country not found")
    public ObjectNode getCountry(
            @Parameter(description = "Country name as in 'code' or any language of 'name' (exact match, case-insensitive), e.g. Germany")
            @QueryParam("name") String name,

            @Parameter(description = "Country key (exact match, case-insensitive); same as 'code', e.g. Germany")
            @QueryParam("key") String key,

            @Parameter(description = "ISO 3166-1 code of the country, e.g. JP (case-insensitive)")
            @QueryParam("iso") String iso
    ) {
        if (isBlank(name) && isBlank(key) && isBlank(iso)) {
            throw new BadRequestException("One of 'name', 'key' or 'iso' must be provided.");
        }
        return countryService.find(name, key, iso)
                .orElseThrow(() -> new NotFoundException("Country not found."));
    }

    private static boolean isBlank(String s) {
        return s == null || s.isBlank();
    }
}
