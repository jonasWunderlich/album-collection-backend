package com.hss.common;

import java.util.Locale;

/** Small text helpers shared by the services. */
public final class Texts {

    private Texts() {
    }

    /** Lower-case, trimmed value as used for every case-insensitive comparison. */
    public static String normalize(String s) {
        return s.trim().toLowerCase(Locale.ROOT);
    }

    public static boolean isBlank(String s) {
        return s == null || s.isBlank();
    }

    public static String blankToNull(String s) {
        return isBlank(s) ? null : s;
    }
}
