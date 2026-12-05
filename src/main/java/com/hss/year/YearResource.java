package com.hss.year;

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
 * REST resource for year details.
 */
@Path("/year")
@Produces(MediaType.APPLICATION_JSON)
@Tag(name = "Year", description = "Details about years")
public class YearResource {

    @Inject
    YearService yearService;

    @GET
    @Operation(
            summary = "Get year details",
            description = "Returns the entry of year.json whose 'year' field matches the given value."
    )
    @APIResponse(responseCode = "200", description = "Year entry from the JSON file (only the fields the frontend reads)",
            content = @Content(mediaType = MediaType.APPLICATION_JSON, schema = @Schema(type = SchemaType.OBJECT)))
    @APIResponse(responseCode = "400", description = "'year' not given")
    @APIResponse(responseCode = "404", description = "Year not found")
    public ObjectNode getYear(
            @Parameter(description = "Year, e.g. 2026", example = "2026")
            @QueryParam("year") String year
    ) {
        if (year == null || year.isBlank()) {
            throw new BadRequestException("'year' must be provided.");
        }
        return yearService.findYear(year)
                .orElseThrow(() -> new NotFoundException("Year not found."));
    }
}
