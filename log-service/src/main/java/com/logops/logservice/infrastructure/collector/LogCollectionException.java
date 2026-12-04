package com.logops.logservice.infrastructure.collector;

public class LogCollectionException extends RuntimeException {
    public LogCollectionException(String message) {
        super(message);
    }

    public LogCollectionException(String message, Throwable cause) {
        super(message, cause);
    }
}
