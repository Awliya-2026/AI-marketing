package com.hackathon.bookingsystem.console;

import java.time.LocalDateTime;

/** A customer's appointment, assigned to a service and optionally a staff member. */
final class Booking {
    final int id;
    final int customerId;
    final int serviceId;
    int staffId;
    LocalDateTime start;
    String status;
    String promotionCode;
    double total;

    Booking(int id, int customerId, int serviceId, int staffId, LocalDateTime start,
            String status, String promotionCode, double total) {
        this.id = id;
        this.customerId = customerId;
        this.serviceId = serviceId;
        this.staffId = staffId;
        this.start = start;
        this.status = status;
        this.promotionCode = promotionCode;
        this.total = total;
    }
}
