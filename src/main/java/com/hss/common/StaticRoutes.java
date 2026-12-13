package com.hss.common;

import io.quarkus.runtime.StartupEvent;
import io.vertx.core.http.HttpHeaders;
import io.vertx.core.http.HttpMethod;
import io.vertx.ext.web.Router;
import io.vertx.ext.web.RoutingContext;
import io.vertx.ext.web.handler.FileSystemAccess;
import io.vertx.ext.web.handler.StaticHandler;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.event.Observes;
import org.eclipse.microprofile.config.inject.ConfigProperty;
import org.jboss.logging.Logger;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Optional;

/**
 * Static files served next to the REST endpoints: the cover images and the frontend.
 * <p>
 * <b>Covers</b>: {@code /cover/*} comes from the folder {@code cover.dir} (default {@code /var/www/mymusic/cover}),
 * e.g. {@code /cover/1979/germs--gi.webp} and {@code /cover/hd/1979/germs--gi.avif}.
 * <p>
 * <b>Frontend</b>: served from a folder on disk ({@code frontend.dir}), so it can be swapped without rebuilding the
 * native executable: copy the new build into the folder, reload the browser. No restart needed.
 * <ul>
 *   <li>Files in the folder win over a frontend bundled in {@code META-INF/resources}; without {@code frontend.dir}
 *       the bundled one is served as before.</li>
 *   <li>API paths are not affected: a path without a matching file goes on to the REST endpoints.</li>
 *   <li>Angular routes (e.g. {@code /album/1979/germs--gi}) that are neither a file nor an endpoint get
 *       {@code index.html}, when the browser asks for HTML.</li>
 *   <li>{@code index.html} is sent with {@code Cache-Control: no-cache}, so a swapped frontend shows up at once;
 *       other files are revalidated with ETag / Last-Modified.</li>
 * </ul>
 */
@ApplicationScoped
public class StaticRoutes {

    private static final Logger LOG = Logger.getLogger(StaticRoutes.class);

    /** Runs before the REST endpoints; calls the next handler if there is no such file. */
    static final int FILES_ORDER = -100;
    /** Runs after everything else: only requests nobody answered reach it. */
    static final int FALLBACK_ORDER = Integer.MAX_VALUE - 10;

    /** URL prefix of the cover images. */
    static final String COVER_PATH = "/cover/";

    @ConfigProperty(name = "cover.dir")
    String coverDir;

    @ConfigProperty(name = "frontend.dir")
    Optional<String> frontendDir;

    void installRoutes(@Observes StartupEvent startupEvent, Router router) {
        installCovers(router);
        installFrontend(router);
    }

    private void installCovers(Router router) {
        Path dir = Path.of(coverDir).toAbsolutePath().normalize();
        if (!Files.isDirectory(dir)) {
            LOG.warnf("cover.dir %s is not a folder; %s* will answer 404", dir, COVER_PATH);
        }
        router.route(COVER_PATH + "*").handler(StaticHandler.create(FileSystemAccess.ROOT, dir.toString()));
    }

    private void installFrontend(Router router) {
        if (frontendDir.isEmpty() || frontendDir.get().isBlank()) {
            return;
        }
        Path dir = Path.of(frontendDir.get()).toAbsolutePath().normalize();
        if (!Files.isDirectory(dir)) {
            LOG.warnf("frontend.dir %s is not a folder; serving the bundled frontend (if any) instead", dir);
            return;
        }
        Path index = dir.resolve("index.html");

        StaticHandler files = StaticHandler.create(FileSystemAccess.ROOT, dir.toString())
                .setIndexPage("index.html")
                .setCachingEnabled(false) // files change when the frontend is swapped
                .setDefaultContentEncoding("UTF-8");

        router.route().order(FILES_ORDER).method(HttpMethod.GET).method(HttpMethod.HEAD).handler(ctx -> {
            if (isHtml(ctx.normalizedPath())) noCache(ctx);
            files.handle(ctx);
        });

        router.route().order(FALLBACK_ORDER).method(HttpMethod.GET).handler(ctx -> {
            if (isAppRoute(ctx) && Files.isRegularFile(index)) {
                noCache(ctx);
                ctx.response().putHeader(HttpHeaders.CONTENT_TYPE, "text/html; charset=UTF-8");
                ctx.response().sendFile(index.toString());
            } else {
                ctx.next();
            }
        });

        LOG.infof("Serving the frontend from %s", dir);
    }

    /** A browser navigation to a frontend route: HTML wanted, no file extension, not an internal path. */
    static boolean isAppRoute(RoutingContext ctx) {
        String path = ctx.normalizedPath();
        String accept = ctx.request().getHeader(HttpHeaders.ACCEPT);
        if (accept == null || !accept.contains("text/html")) return false;
        if (path.startsWith("/q/") || path.startsWith("/swagger-ui") || path.startsWith(COVER_PATH)) return false;
        String last = path.substring(path.lastIndexOf('/') + 1);
        return !last.contains(".");
    }

    private static boolean isHtml(String path) {
        return path.endsWith("/") || path.endsWith(".html");
    }

    private static void noCache(RoutingContext ctx) {
        ctx.response().putHeader(HttpHeaders.CACHE_CONTROL, "no-cache");
    }
}
