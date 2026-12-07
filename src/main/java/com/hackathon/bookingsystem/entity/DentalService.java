package com.hackathon.bookingsystem.entity;

import jakarta.persistence.Entity;
import jakarta.persistence.Table;

/** Dental clinic service with a strict cancellation fee policy. */
@Entity
@Table(name = "dental_service")
public class DentalService extends Service {

    public DentalService() {
    }

    public DentalService(String serviceName, String description, double price) {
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
