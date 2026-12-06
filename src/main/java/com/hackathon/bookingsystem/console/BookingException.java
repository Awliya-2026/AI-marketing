package com.hackathon.bookingsystem.console;

/** Checked exception for booking and policy rule violations. */
class BookingException extends Exception {
    BookingException(String message) {
        super(message);
    }
}
