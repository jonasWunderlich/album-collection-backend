package com.hss.world;

import jakarta.inject.Inject;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.NotFoundException;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.CacheControl;
import jakarta.ws.rs.HeaderParam;
import jakarta.ws.rs.core.HttpHeaders;
import jakarta.ws.rs.core.EntityTag;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import org.eclipse.microprofile.openapi.annotations.Operation;
import org.eclipse.microprofile.openapi.annotations.media.Content;
import org.eclipse.microprofile.openapi.annotations.media.Schema;
import org.eclipse.microprofile.openapi.annotations.responses.APIResponse;
import org.eclipse.microprofile.openapi.annotations.tags.Tag;

/**
 * REST resource that returns the world overview (formerly world.json).
 */
@Path("/world")
@Produces(MediaType.APPLICATION_JSON)
@Tag(name = "World", description = "World overview data")
public class WorldResource {

    @Inject
    WorldService worldService;

    @GET
    @Operation(
            summary = "Get world data",
            description = "Returns the overview of the whole collection for the globe view, unchanged from music.db. Supports ETag / If-None-Match."
    )
    @APIResponse(responseCode = "200", description = "The world overview",
            content = @Content(mediaType = MediaType.APPLICATION_JSON, schema = @Schema(implementation = World.class)))
    @APIResponse(responseCode = "404", description = "The overview is missing in music.db")
    @APIResponse(responseCode = "304", description = "The overview has not changed since the ETag sent in If-None-Match")
    public Response getWorld(@HeaderParam(HttpHeaders.IF_NONE_MATCH) String ifNoneMatch,
                             @HeaderParam(HttpHeaders.ACCEPT_ENCODING) String acceptEncoding) {
        byte[] content = worldService.content()
                .orElseThrow(() -> new NotFoundException("World overview not available."));
        EntityTag etag = new EntityTag(worldService.etag());
        CacheControl cacheControl = new CacheControl();
        cacheControl.setNoCache(true); // may be cached, but must be revalidated with the ETag

        if (matches(ifNoneMatch, etag)) {
            return Response.notModified(etag).cacheControl(cacheControl).build();
        }
        if (acceptsGzip(acceptEncoding)) {
            // pre-compressed on startup; the Content-Encoding header keeps Quarkus from compressing it again
            return Response.ok(worldService.gzippedContent().orElseThrow(), MediaType.APPLICATION_JSON_TYPE)
                    .header(HttpHeaders.CONTENT_ENCODING, "gzip")
                    .header(HttpHeaders.VARY, HttpHeaders.ACCEPT_ENCODING)
                    .tag(etag)
                    .cacheControl(cacheControl)
                    .build();
        }
        return Response.ok(content, MediaType.APPLICATION_JSON_TYPE)
                .header(HttpHeaders.VARY, HttpHeaders.ACCEPT_ENCODING)
                .tag(etag)
                .cacheControl(cacheControl)
                .build();
    }

    /** True if the Accept-Encoding header allows gzip (and does not exclude it with q=0). */
    static boolean acceptsGzip(String acceptEncoding) {
        if (acceptEncoding == null) return false;
        for (String part : acceptEncoding.split(",")) {
            String[] tokens = part.trim().split(";");
            if (tokens[0].trim().equalsIgnoreCase("gzip")) {
                for (int i = 1; i < tokens.length; i++) {
                    String t = tokens[i].trim().replace(" ", "");
                    if (t.equals("q=0") || t.matches("q=0\\.0*")) return false;
                }
                return true;
            }
        }
        return false;
    }

    /** True if the If-None-Match header lists the given tag (weak or strong) or is "*". */
    static boolean matches(String ifNoneMatch, EntityTag etag) {
        if (ifNoneMatch == null || ifNoneMatch.isBlank()) return false;
        String quoted = "\"" + etag.getValue() + "\"";
        for (String candidate : ifNoneMatch.split(",")) {
            String c = candidate.trim();
            if (c.startsWith("W/")) c = c.substring(2);
            if (c.equals("*") || c.equals(quoted)) return true;
        }
        return false;
    }
}
