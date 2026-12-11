package com.hss.common;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;

/**
 * Maps lookup values (name, Discogs id, ISO code, …) to the primary key of a table row, ignoring case and
 * surrounding whitespace. Built once on startup from a small query, so a request needs only one lookup by
 * primary key. If several rows share a value, the first one wins.
 */
public class LookupIndex {

    private final Map<String, Map<String, String>> indexes = new HashMap<>();

    public void add(String lookupKey, String value, String primaryKey) {
        if (value == null || value.isBlank() || primaryKey == null) return;
        indexes.computeIfAbsent(lookupKey, k -> new HashMap<>()).putIfAbsent(normalize(value), primaryKey);
    }

    public Optional<String> find(String lookupKey, String value) {
        if (value == null || value.isBlank()) return Optional.empty();
        return Optional.ofNullable(indexes.getOrDefault(lookupKey, Map.of()).get(normalize(value)));
    }

    public int size(String lookupKey) {
        return indexes.getOrDefault(lookupKey, Map.of()).size();
    }

    public static String normalize(String s) {
        return s.trim().toLowerCase(Locale.ROOT);
    }
}
