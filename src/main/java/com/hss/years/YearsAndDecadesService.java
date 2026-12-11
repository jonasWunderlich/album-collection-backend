package com.hss.years;

import com.hss.period.PeriodService;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;

import java.util.List;

/**
 * Release years and decades that exist in the collection (for the navigation), newest first.
 * Computed from the album list (formerly releaseYears.json).
 */
@ApplicationScoped
public class YearsAndDecadesService {

    @Inject
    PeriodService periodService;

    public YearsAndDecadesResponse getYearsAndDecades() {
        List<String> years = periodService.years().stream().map(String::valueOf).toList();
        List<String> decades = periodService.decades().stream().map(String::valueOf).toList();
        return new YearsAndDecadesResponse(years, decades);
    }
}
