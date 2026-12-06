package com.hackathon.bookingsystem.console;

import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;

/** Dental cancellation policy: half price within 24 hours. */
final class DentalService extends Service {
    DentalService(int id, String businessName, String name, String category, double price, int durationMinutes) {
        super(id, businessName, name, category, price, durationMinutes);
    }

    @Override
    String typeName() {
        return "DENTAL";
    }

    @Override
    double cancellationFee(LocalDateTime start, LocalDateTime now) {
        return now.isBefore(start) && ChronoUnit.HOURS.between(now, start) < 24 ? price * 0.5 : 0;
    }
}
