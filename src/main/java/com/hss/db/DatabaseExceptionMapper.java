package com.hss.db;

import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import org.jboss.logging.Logger;
import org.jboss.resteasy.reactive.server.ServerExceptionMapper;

/**
 * A failed query (e.g. music.db was removed or replaced while the backend runs) answers 503 with a short text
 * instead of a bare 500; the cause goes to the log.
 */
public class DatabaseExceptionMapper {

    private static final Logger LOG = Logger.getLogger(DatabaseExceptionMapper.class);

    @ServerExceptionMapper
    public Response map(DatabaseException e) {
        LOG.error(e.getMessage(), e);
        return Response.status(Response.Status.SERVICE_UNAVAILABLE)
                .type(MediaType.TEXT_PLAIN_TYPE)
                .entity("music.db is not available. Check the file and restart the backend.")
                .build();
    }
}
