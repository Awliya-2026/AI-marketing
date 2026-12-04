package com.hackathon.bookingsystem.exception;

/** BR05: thrown when a reschedule/cancel violates the business booking policy. */
public class PolicyViolationException extends BookingException {
    public PolicyViolationException(String message) {
        super("BR05", message);
    }
}
