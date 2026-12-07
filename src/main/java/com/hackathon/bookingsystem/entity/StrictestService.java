package com.hackathon.bookingsystem.entity;

import jakarta.persistence.Entity;
import jakarta.persistence.Table;

/** Strictest policy service: full charge within 48 hours (e.g. overnight stays). */
@Entity
@Table(name = "strictest_service")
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
}
