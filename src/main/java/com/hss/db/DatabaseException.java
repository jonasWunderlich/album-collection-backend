package com.hss.db;

/** A query against music.db failed (e.g. the file was removed while the backend runs). */
public class DatabaseException extends RuntimeException {
    public DatabaseException(String message, Throwable cause) {
        super(message, cause);
    }
}
