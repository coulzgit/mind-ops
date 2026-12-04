package com.logops.logservice.application.port.out;

public class TicketPublicationException extends RuntimeException {
    public TicketPublicationException(String message) {
        super(message);
    }

    public TicketPublicationException(String message, Throwable cause) {
        super(message, cause);
    }
}
