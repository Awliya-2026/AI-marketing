package com.hackathon.bookingsystem.exception;

/** Thrown when someone tries to complete an appointment before its slot ends. */
public class SlotNotFinishedException extends BookingException {
    public SlotNotFinishedException(String message) {
        super("E01", message);
    }
}
