package com.hss.period;

import jakarta.inject.Inject;
import jakarta.ws.rs.BadRequestException;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.NotFoundException;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.QueryParam;
import jakarta.ws.rs.core.MediaType;
import org.eclipse.microprofile.openapi.annotations.Operation;
import org.eclipse.microprofile.openapi.annotations.media.Content;
import org.eclipse.microprofile.openapi.annotations.media.Schema;
import org.eclipse.microprofile.openapi.annotations.parameters.Parameter;
import org.eclipse.microprofile.openapi.annotations.responses.APIResponse;
import org.eclipse.microprofile.openapi.annotations.tags.Tag;

/** Summary of a release year. */
@Path("/year")
@Produces(MediaType.APPLICATION_JSON)
@Tag(name = "Year", description = "Details about years")
public class YearResource {

    @Inject
    PeriodService periodService;

    @GET
    @Operation(summary = "Get year details",
            description = "Summary of a release year computed from the albums (genres, styles, countries, cities, labels, artists, highlights) plus the AI text.")
    @APIResponse(responseCode = "200", description = "The year",
            content = @Content(mediaType = MediaType.APPLICATION_JSON, schema = @Schema(implementation = PeriodSummary.class)))
    @APIResponse(responseCode = "400", description = "'year' not given or not a number")
    @APIResponse(responseCode = "404", description = "No albums in this year")
    public PeriodSummary getYear(
            @Parameter(description = "Year, e.g. 1979", example = "1979") @QueryParam("year") String year) {
        return periodService.year(PeriodParams.parse("year", year, false))
                .orElseThrow(() -> new NotFoundException("Year not found."));
    }

}
