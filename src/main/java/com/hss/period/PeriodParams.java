package com.hss.period;

import jakarta.ws.rs.BadRequestException;

/** Shared parameter handling of the year and decade endpoints. */
final class PeriodParams {

    private PeriodParams() {
    }

    static int parse(String name, String value, boolean allowS) {
        if (value == null || value.isBlank()) {
            throw new BadRequestException("'" + name + "' must be provided.");
        }
        String v = value.trim();
        if (allowS && (v.endsWith("s") || v.endsWith("S"))) v = v.substring(0, v.length() - 1);
        try {
            return Integer.parseInt(v);
        } catch (NumberFormatException e) {
            throw new BadRequestException("'" + name + "' must be a number.");
        }
    }
}
