package com.hackathon.bookingsystem.entity;

import jakarta.persistence.Entity;
import jakarta.persistence.Table;

/** Salon service with a lenient cancellation fee policy. */
@Entity
@Table(name = "salon_service")
public class SalonService extends Service {

    public SalonService() {
    }

    public SalonService(String serviceName, String description, double price) {
        super(serviceName, description, price);
    }

    @Override
    public double calculateCancellationFee(Appointment appointment) {
        // Salon is lenient: flat RM10 fee only for same-day cancellations
        return appointment.isMoreThan24HoursAway() ? 0.0 : 10.0;
    }
}
