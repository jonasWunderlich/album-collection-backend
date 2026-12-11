package com.hss.common;

import com.fasterxml.jackson.annotation.JsonInclude;
import io.quarkus.runtime.annotations.RegisterForReflection;
import org.eclipse.microprofile.openapi.annotations.media.Schema;

/** A link to another site, e.g. {@code {"portal": "wikipedia", "lang": "de", "url": "…"}}. */
@RegisterForReflection
@JsonInclude(JsonInclude.Include.NON_NULL)
@Schema(name = "Link")
public class Link {
    @Schema(description = "Short site name: rateyourmusic, allmusic, wikidata, wikipedia, discogs, discogsMaster, musicbrainz, bandcamp, youtube, …; unknown sites by their domain")
    public String portal;
    @Schema(description = "Language, for wikipedia links")
    public String lang;
    public String url;
    public String title;
}
