package com.hackathon.bookingsystem.console;

/** Raised when staff attempts to finish an appointment before its end time. */
final class SlotNotFinishedException extends BookingException {
    SlotNotFinishedException(String message) {
        super(message);
    }
}
