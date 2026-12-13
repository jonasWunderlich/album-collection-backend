package com.hss.db;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import org.eclipse.microprofile.health.HealthCheck;
import org.eclipse.microprofile.health.HealthCheckResponse;
import org.eclipse.microprofile.health.Readiness;

/**
 * GET /q/health/ready: UP while music.db can be read (e.g. after a deploy, before switching traffic or as a check
 * in the pipeline), with the export date of the file.
 */
@Readiness
@ApplicationScoped
public class MusicDatabaseHealthCheck implements HealthCheck {

    @Inject
    MusicDatabase db;

    @Override
    public HealthCheckResponse call() {
        try {
            db.query("SELECT 1", rs -> rs.getInt(1));
            return HealthCheckResponse.named("music.db").up()
                    .withData("exportedAt", db.meta("exportedAt").orElse("?"))
                    .build();
        } catch (DatabaseException e) {
            return HealthCheckResponse.named("music.db").down()
                    .withData("error", String.valueOf(e.getCause() != null ? e.getCause().getMessage() : e.getMessage()))
                    .build();
        }
    }
}
