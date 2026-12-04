package com.logops.logservice.application.port.out;

public class LogClassificationException extends RuntimeException {
    public LogClassificationException(String message) {
        super(message);
    }

    public LogClassificationException(String message, Throwable cause) {
        super(message, cause);
    }
}
