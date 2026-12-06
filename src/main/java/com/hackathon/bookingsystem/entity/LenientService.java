package com.hackathon.bookingsystem.entity;

import jakarta.persistence.Entity;

/** Salon service: flexible 60-minute slots, small flat fee. */
@Entity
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

    @Override
    public int getSlotDurationMinutes() {
        return 60;
    }
}
