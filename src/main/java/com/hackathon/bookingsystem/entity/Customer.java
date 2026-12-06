package com.hackathon.bookingsystem.entity;

import jakarta.persistence.Entity;

@Entity
public class Customer extends User {

    private boolean marketingPreference = true;

    public Customer() {
    }

    public Customer(String fullName, String email, String passwordHash) {
        super(fullName, email, passwordHash);
    }

    @Override
    public String getDashboardSummary() {
        return "Customer dashboard: bookings, reviews and notifications for " + getFullName();
    }

    public boolean isMarketingPreference() {
        return marketingPreference;
    }

    public void setMarketingPreference(boolean marketingPreference) {
        this.marketingPreference = marketingPreference;
    }
}
