package com.sahil.library.dao;

/** Unchecked wrapper for {@link java.sql.SQLException}. */
public class DataAccessException extends RuntimeException {
    public DataAccessException(String message, Throwable cause) {
        super(message, cause);
    }

    public DataAccessException(String message) {
        super(message);
    }
}
