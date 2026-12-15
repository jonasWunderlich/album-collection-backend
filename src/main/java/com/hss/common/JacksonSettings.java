package com.hss.common;

import io.quarkus.jackson.JsonMapperBuilderCustomizer;
import jakarta.inject.Singleton;
import tools.jackson.databind.MapperFeature;
import tools.jackson.databind.json.JsonMapper;

/**
 * Keeps the JSON output as it was with Jackson 2: fields in declaration order. Jackson 3 sorts them alphabetically
 * by default, which would change every response (same content, other order).
 */
@Singleton
public class JacksonSettings implements JsonMapperBuilderCustomizer {

    @Override
    public void customize(JsonMapper.Builder builder) {
        builder.disable(MapperFeature.SORT_PROPERTIES_ALPHABETICALLY);
    }
}
