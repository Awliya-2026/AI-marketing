package com.hackathon.bookingsystem.exception;

/**
 * Base class for all custom business exceptions in TapBook.
 * Thrown by service classes and caught by controllers (via exception handlers).
 */
public class BookingException extends RuntimeException {

    private final String errorCode;

    public BookingException(String errorCode, String message) {
        super(message);
        this.errorCode = errorCode;
    }

    public String getErrorCode() {
        return errorCode;
    }
}
