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

    @Schema(hidden = true)
    private final Map<String, Object> additional = new LinkedHashMap<>();

    @JsonAnySetter
    public void setAdditional(String name, Object value) {
        additional.put(name, value);
    }

    @JsonAnyGetter
    @Schema(hidden = true)
    public Map<String, Object> getAdditional() {
        return additional;
    }
}
