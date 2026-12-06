package com.hackathon.bookingsystem.exception;

/** BR03: thrown when a customer books an already-taken slot. */
public class DoubleBookingException extends BookingException {
    public DoubleBookingException(String message) {
        super("BR03", message);
    }
}
