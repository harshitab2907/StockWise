package com.stockwise.exception;

public class ResourceNotFoundException extends StockWiseException {
    public ResourceNotFoundException(String message) {
        super(message);
    }
}
