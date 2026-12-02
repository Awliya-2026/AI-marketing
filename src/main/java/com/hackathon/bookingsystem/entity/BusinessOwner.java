package com.hackathon.bookingsystem.entity;

import jakarta.persistence.Entity;

@Entity
public class BusinessOwner extends User {

    public BusinessOwner() {
    }

    public BusinessOwner(String fullName, String email, String passwordHash) {
        super(fullName, email, passwordHash);
    }

    @Override
    public String getDashboardSummary() {
        return "Owner dashboard: appointments, promotions and analytics for " + getFullName();
    }
}
