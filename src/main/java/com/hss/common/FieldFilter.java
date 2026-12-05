package com.hss.common;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ObjectNode;

import java.util.Collection;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;

/**
 * Keeps only the listed fields of a JSON tree and removes all others, in place.
 * <p>
 * Fields are given as dot paths, e.g. {@code "name"}, {@code "about.text"}, {@code "totals.albums"}:
 * <ul>
 *   <li>A field without sub-paths ({@code "description"}) is kept with its whole value.</li>
 *   <li>A field with sub-paths ({@code "about.text"}) keeps only those sub-fields. If its value is a list,
 *       every object in the list is filtered that way; plain values in the list (strings, numbers) stay.</li>
 * </ul>
 * Used to drop the parts of the data files that the frontend never reads, so they neither take up
 * memory nor end up in the responses.
 */
public final class FieldFilter {

    /** Field → filter for its value; {@code null} keeps the whole value. */
    private final Map<String, FieldFilter> fields = new HashMap<>();

    private FieldFilter() {
    }

    public static FieldFilter of(String... paths) {
        return of(java.util.List.of(paths));
    }

    public static FieldFilter of(Collection<String> paths) {
        FieldFilter root = new FieldFilter();
        for (String path : paths) {
            root.add(path);
        }
        return root;
    }

    private void add(String path) {
        int dot = path.indexOf('.');
        if (dot < 0) {
            fields.putIfAbsent(path, null);
            return;
        }
        String head = path.substring(0, dot);
        FieldFilter child = fields.get(head);
        if (child == null) {
            child = new FieldFilter();
            fields.put(head, child);
        }
        child.add(path.substring(dot + 1));
    }

    /**
     * Removes every field that is not listed from the node (an object, or a list of objects).
     */
    public void apply(JsonNode node) {
        if (node == null) return;
        if (node.isArray()) {
            for (JsonNode element : node) {
                apply(element);
            }
        } else if (node.isObject()) {
            Iterator<Map.Entry<String, JsonNode>> it = ((ObjectNode) node).fields();
            while (it.hasNext()) {
                Map.Entry<String, JsonNode> field = it.next();
                if (!fields.containsKey(field.getKey())) {
                    it.remove();
                    continue;
                }
                FieldFilter child = fields.get(field.getKey());
                if (child != null) {
                    child.apply(field.getValue());
                }
            }
        }
    }
}
