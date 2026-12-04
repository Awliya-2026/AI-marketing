package com.hackathon.bookingsystem.exception;

/** Thrown when a non-customer account tries a customer-only action. */
public class NotCustomerException extends BookingException {
    public NotCustomerException(String message) {
        super("E02", message);
    }
}
