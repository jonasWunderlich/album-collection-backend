package com.hss.db;

import com.fasterxml.jackson.core.JsonParser;
import com.fasterxml.jackson.core.JsonToken;
import com.fasterxml.jackson.databind.DeserializationContext;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.JavaType;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.deser.DeserializationProblemHandler;
import com.fasterxml.jackson.databind.deser.std.StdDeserializer;
import com.fasterxml.jackson.databind.module.SimpleModule;
import com.fasterxml.jackson.databind.node.ObjectNode;
import jakarta.inject.Inject;
import jakarta.inject.Singleton;
import org.jboss.logging.Logger;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Turns database rows (as JSON objects) into the typed models, forgiving about the shape of single values.
 * <p>
 * The json columns come from many sources and are not validated by the crawler, so a value can have another shape
 * than the model expects (e.g. {@code {"name": "X"}} where a name is expected). Rather than failing the whole request,
 * <ul>
 *   <li>an object where text is expected gives its {@code name} (or {@code text}/{@code en}) value,</li>
 *   <li>a single value where a list is expected becomes a list of one,</li>
 *   <li>any other mismatch leaves that one field empty and is logged once per field.</li>
 * </ul>
 */
@Singleton
public class DbMapper {

    private static final Logger LOG = Logger.getLogger(DbMapper.class);

    private final ObjectMapper mapper;
    private final Set<String> warned = ConcurrentHashMap.newKeySet();

    @Inject
    public DbMapper(ObjectMapper objectMapper) {
        SimpleModule lenient = new SimpleModule("lenient-db-values");
        lenient.addDeserializer(String.class, new LenientStringDeserializer());
        this.mapper = objectMapper.copy()
                .registerModule(lenient)
                .configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false)
                .configure(DeserializationFeature.ACCEPT_SINGLE_VALUE_AS_ARRAY, true)
                .configure(DeserializationFeature.FAIL_ON_NULL_FOR_PRIMITIVES, false)
                .addHandler(new SkipMismatch());
    }

    public <T> T convert(ObjectNode node, Class<T> type) {
        try {
            return mapper.treeToValue(node, type);
        } catch (IOException e) {
            throw new DatabaseException("Cannot read " + type.getSimpleName() + " from music.db", e);
        }
    }

    /** Text of a plain value or of a named object ({@code {"name": "Germs"}}); null if there is none. */
    static String textOf(JsonNode node) {
        if (node == null || node.isNull() || node.isMissingNode()) return null;
        if (node.isValueNode()) {
            String text = node.asText();
            return text.isBlank() ? null : text;
        }
        if (node.isObject()) {
            for (String field : List.of("name", "text", "title", "en", "de")) {
                String text = textOf(node.get(field));
                if (text != null) return text;
            }
            return null;
        }
        List<String> parts = new ArrayList<>();
        for (JsonNode element : node) {
            String text = textOf(element);
            if (text != null) parts.add(text);
        }
        return parts.isEmpty() ? null : String.join(", ", parts);
    }

    private static final class LenientStringDeserializer extends StdDeserializer<String> {
        LenientStringDeserializer() {
            super(String.class);
        }

        @Override
        public String deserialize(JsonParser p, DeserializationContext ctxt) throws IOException {
            JsonToken token = p.currentToken();
            if (token == JsonToken.START_OBJECT || token == JsonToken.START_ARRAY) {
                return textOf(p.readValueAsTree());
            }
            return p.getValueAsString();
        }
    }

    private final class SkipMismatch extends DeserializationProblemHandler {
        @Override
        public Object handleUnexpectedToken(DeserializationContext ctxt, JavaType targetType, JsonToken t,
                                            JsonParser p, String failureMsg) throws IOException {
            warn(p, targetType.toString());
            p.skipChildren();
            return null;
        }

        @Override
        public Object handleWeirdStringValue(DeserializationContext ctxt, Class<?> targetType, String value,
                                             String failureMsg) {
            warn(ctxt.getParser(), targetType.getSimpleName());
            return null;
        }

        @Override
        public Object handleWeirdNumberValue(DeserializationContext ctxt, Class<?> targetType, Number value,
                                             String failureMsg) {
            warn(ctxt.getParser(), targetType.getSimpleName());
            return null;
        }
    }

    private void warn(JsonParser p, String expected) {
        String field = p == null || p.getParsingContext() == null ? "?" : p.getParsingContext().pathAsPointer().toString();
        String key = field.replaceAll("/\\d+", "/*") + " " + expected;
        if (warned.add(key)) {
            LOG.warnf("music.db: value at %s does not fit %s, left empty (logged once per field)", field, expected);
        }
    }
}
