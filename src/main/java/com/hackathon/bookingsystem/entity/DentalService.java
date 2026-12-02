package com.hackathon.bookingsystem.entity;

import jakarta.persistence.Entity;

/** Dental clinic service: fixed 45-minute slots, strict fee policy. */
@Entity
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

    @Override
    public int getSlotDurationMinutes() {
        return 45;
    }
}
