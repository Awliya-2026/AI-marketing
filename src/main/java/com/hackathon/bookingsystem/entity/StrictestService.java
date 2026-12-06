package com.hackathon.bookingsystem.entity;

import jakarta.persistence.Entity;

/** Hotel booking: full-day slots, strictest fee policy (business depends on it). */
@Entity
public class StrictestService extends Service {

    public StrictestService() {
    }

    public StrictestService(String serviceName, String description, double price) {
        super(serviceName, description, price);
    }

    @Override
    public double calculateCancellationFee(Appointment appointment) {
        // Hotels: one night's charge within 48h of check-in, free otherwise
        if (appointment.isMoreThan48HoursAway()) {
            return 0.0;
        }
        return getPrice();
    }

    @Override
    public int getSlotDurationMinutes() {
        return 24 * 60; // hotel bookings occupy a whole day (check-in day)
    }
}
