package com.hackathon.bookingsystem.entity;

import jakarta.persistence.Entity;
import jakarta.persistence.Table;

/** Strict policy service: 50% cancellation fee within 24 hours. */
@Entity
@Table(name = "strict_service")
public class StrictService extends Service {

    public StrictService() {
    }

    public StrictService(String serviceName, String description, double price) {
        super(serviceName, description, price);
    }

    @Override
    public double calculateCancellationFee(Appointment appointment) {
        // No fee if cancelled more than 24h before, otherwise 50% of price
        if (appointment.isMoreThan24HoursAway()) {
            return 0.0;
        }
        return getPrice() * 0.5;
    }
}
