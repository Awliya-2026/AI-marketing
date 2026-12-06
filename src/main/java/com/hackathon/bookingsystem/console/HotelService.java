package com.hackathon.bookingsystem.console;

import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;

/** Hotel cancellation policy: full price within 48 hours. */
final class HotelService extends Service {
    HotelService(int id, String businessName, String name, String category, double price, int durationMinutes) {
        super(id, businessName, name, category, price, durationMinutes);
    }

    @Override
    String typeName() {
        return "HOTEL";
    }

    @Override
    double cancellationFee(LocalDateTime start, LocalDateTime now) {
        return now.isBefore(start) && ChronoUnit.HOURS.between(now, start) < 48 ? price : 0;
    }
}
