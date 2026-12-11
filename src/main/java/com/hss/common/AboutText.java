package com.hss.common;

import com.fasterxml.jackson.annotation.JsonInclude;
import io.quarkus.runtime.annotations.RegisterForReflection;
import org.eclipse.microprofile.openapi.annotations.media.Schema;

/** A longer text about an artist, label, genre, … with its source (Wikipedia, Discogs, …). */
@RegisterForReflection
@JsonInclude(JsonInclude.Include.NON_NULL)
@Schema(name = "AboutText")
public class AboutText {
    @Schema(description = "Source, e.g. wikipedia, discogs")
    public String portal;
    public String lang;
    public String title;
    public String url;
    public String text;
    public String license;
}
