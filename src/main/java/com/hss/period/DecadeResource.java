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

/** Summary of a decade. */
@Path("/decade")
@Produces(MediaType.APPLICATION_JSON)
@Tag(name = "Decade", description = "Details about decades")
public class DecadeResource {

    @Inject
    PeriodService periodService;

    @GET
    @Operation(summary = "Get decade details",
            description = "Summary of a decade computed from the albums, with albums per year, plus the AI text.")
    @APIResponse(responseCode = "200", description = "The decade",
            content = @Content(mediaType = MediaType.APPLICATION_JSON, schema = @Schema(implementation = PeriodSummary.class)))
    @APIResponse(responseCode = "400", description = "'decade' not given or not a number")
    @APIResponse(responseCode = "404", description = "No albums in this decade")
    public PeriodSummary getDecade(
            @Parameter(description = "First year of the decade, e.g. 1980 (1980s also works)", example = "1980")
            @QueryParam("decade") String decade) {
        return periodService.decade(PeriodParams.parse("decade", decade, true))
                .orElseThrow(() -> new NotFoundException("Decade not found."));
    }

}
