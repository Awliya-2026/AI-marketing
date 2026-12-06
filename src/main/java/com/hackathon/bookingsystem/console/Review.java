package com.hackathon.bookingsystem.console;

/** Review submitted by a customer for a completed booking. */
final class Review {
    final int id;
    final int bookingId;
    final int customerId;
    final int rating;
    final String comment;

    Review(int id, int bookingId, int customerId, int rating, String comment) {
        this.id = id;
        this.bookingId = bookingId;
        this.customerId = customerId;
        this.rating = rating;
        this.comment = comment;
    }
}
