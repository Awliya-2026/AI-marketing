package com.hackathon.bookingsystem.console;

import java.time.LocalDateTime;

/** Base service definition; subclasses demonstrate runtime polymorphism. */
abstract class Service {
    final int id;
    final String businessName;
    final String name;
    final String category;
    final double price;
    final int durationMinutes;

    Service(int id, String businessName, String name, String category, double price, int durationMinutes) {
        this.id = id;
        this.businessName = businessName;
        this.name = name;
        this.category = category;
        this.price = price;
        this.durationMinutes = durationMinutes;
    }

    abstract String typeName();

    abstract double cancellationFee(LocalDateTime start, LocalDateTime now);
}
