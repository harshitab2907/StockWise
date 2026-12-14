package com.stockwise.exception;

public class DatabaseException extends StockWiseException {

    public DatabaseException(String message) {
        super(message);
    }

    public DatabaseException(String message, Throwable cause) {
        super(message, cause);
    }
}

