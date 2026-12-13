package com.hss.period;

import java.util.List;

/** Release years and decades with albums, newest first (GET /yearsAndDecades; formerly releaseYears.json). */
@io.quarkus.runtime.annotations.RegisterForReflection
public class YearsAndDecadesResponse {

    public List<String> releaseYears;
    public List<String> decades;

    public YearsAndDecadesResponse(List<String> releaseYears, List<String> decades) {
        this.releaseYears = releaseYears;
        this.decades = decades;
    }
}
