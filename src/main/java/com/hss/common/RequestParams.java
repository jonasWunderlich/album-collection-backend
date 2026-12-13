package com.hss.common;

import jakarta.ws.rs.BadRequestException;

/** Parameter checks shared by the REST resources. */
public final class RequestParams {

    private RequestParams() {
    }

    /** Answers 400 with {@code message} unless at least one of the values is given (not blank). */
    public static void requireAny(String message, String... values) {
        for (String value : values) {
            if (!Texts.isBlank(value)) return;
        }
        throw new BadRequestException(message);
    }
}
