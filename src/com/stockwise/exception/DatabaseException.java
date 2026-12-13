package com.stockwise.exception;

/**
 * Unchecked domain exception wrapping JDBC / SQL persistence failures.
 */
public class DatabaseException extends StockWiseException {

    public DatabaseException(String message) {
        super(message);
    }

    public DatabaseException(String message, Throwable cause) {
        super(message, cause);
    }
}

