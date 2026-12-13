package com.hss.period;

import jakarta.inject.Inject;
import jakarta.ws.rs.*;
import jakarta.ws.rs.core.MediaType;
import org.eclipse.microprofile.openapi.annotations.Operation;
import org.eclipse.microprofile.openapi.annotations.tags.Tag;

/**
 * Release years and decades of the collection, for the navigation.
 */
@Path("/yearsAndDecades")
@Produces(MediaType.APPLICATION_JSON)
@Tag(name = "YearsAndDecades", description = "Release years and decades of the collection")
public class YearsAndDecadesResource {

    @Inject
    PeriodService periodService;

    @GET
    @Operation(
            summary = "Get all found years and corresponding decades",
            description = "Returns the release years and decades that have albums, newest first."
    )
    public YearsAndDecadesResponse getYears() {
        return new YearsAndDecadesResponse(
                periodService.years().stream().map(String::valueOf).toList(),
                periodService.decades().stream().map(String::valueOf).toList());
    }
}
