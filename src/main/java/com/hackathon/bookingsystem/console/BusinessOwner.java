package com.hackathon.bookingsystem.console;

/** Owner/manager account for one business. */
final class BusinessOwner extends User {
    final String businessName;

    BusinessOwner(int id, String name, String email, String password, String businessName) {
        super(id, name, email, password);
        this.businessName = businessName;
    }

    @Override
    String roleName() {
        return "Business owner / manager";
    }
}
