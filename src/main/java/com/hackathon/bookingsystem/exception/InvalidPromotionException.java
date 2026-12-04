package com.hackathon.bookingsystem.exception;

/** BR11: thrown when promotion dates are invalid (expiry not after start). */
public class InvalidPromotionException extends BookingException {
    public InvalidPromotionException(String message) {
        super("BR11", message);
    }
}
