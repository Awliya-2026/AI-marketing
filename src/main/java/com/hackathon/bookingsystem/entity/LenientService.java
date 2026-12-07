package com.hackathon.bookingsystem.entity;

import jakarta.persistence.Entity;
import jakarta.persistence.Table;

/** Lenient policy service: flat RM10 same-day cancellation fee. */
@Entity
@Table(name = "lenient_service")
public class LenientService extends Service {

    public LenientService() {
    }

    public LenientService(String serviceName, String description, double price) {
        super(serviceName, description, price);
    }

    @Override
    public double calculateCancellationFee(Appointment appointment) {
        // Salon is lenient: flat RM10 fee only for same-day cancellations
        return appointment.isMoreThan24HoursAway() ? 0.0 : 10.0;
    }
}
