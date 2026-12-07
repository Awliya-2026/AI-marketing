package com.hackathon.bookingsystem.entity;

import jakarta.persistence.Entity;
import jakarta.persistence.Table;

/** Hotel service with the strictest cancellation fee policy. */
@Entity
@Table(name = "hotel_service")
public class HotelService extends Service {

    public HotelService() {
    }

    public HotelService(String serviceName, String description, double price) {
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
