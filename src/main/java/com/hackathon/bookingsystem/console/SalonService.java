package com.hackathon.bookingsystem.console;

import java.time.LocalDateTime;

/** Salon cancellation policy: RM10 for a same-day cancellation. */
final class SalonService extends Service {
    SalonService(int id, String businessName, String name, String category, double price, int durationMinutes) {
        super(id, businessName, name, category, price, durationMinutes);
    }

    @Override
    String typeName() {
        return "SALON";
    }

    @Override
    double cancellationFee(LocalDateTime start, LocalDateTime now) {
        return now.isBefore(start) && now.toLocalDate().equals(start.toLocalDate()) ? Math.min(10, price) : 0;
    }
}
