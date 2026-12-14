package com.stockwise.exception;

public class InsufficientStockException extends StockWiseException {
    public InsufficientStockException(String message) {
        super(message);
    }
}
