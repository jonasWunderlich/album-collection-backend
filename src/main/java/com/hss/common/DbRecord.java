package com.hss.common;

import com.fasterxml.jackson.annotation.JsonAnyGetter;
import com.fasterxml.jackson.annotation.JsonAnySetter;
import com.fasterxml.jackson.annotation.JsonInclude;
import io.quarkus.runtime.annotations.RegisterForReflection;
import org.eclipse.microprofile.openapi.annotations.media.Schema;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Base of the models read from music.db. Columns that the model does not know yet (the crawler may add columns
 * without a new schema version) are kept here and returned unchanged, so nothing gets lost on the way.
 */
@RegisterForReflection
@JsonInclude(JsonInclude.Include.NON_NULL)
public abstract class DbRecord {

    /** Created on the first unknown column, so records without one (e.g. the album list) carry no map. */
    @Schema(hidden = true)
    private Map<String, Object> additional;

    @JsonAnySetter
    public void setAdditional(String name, Object value) {
        if (additional == null) additional = new LinkedHashMap<>();
        additional.put(name, value);
    }

    @JsonAnyGetter
    @Schema(hidden = true)
    public Map<String, Object> getAdditional() {
        return additional == null ? Map.of() : additional;
    }
}
