package com.hackathon.bookingsystem.console;

/** Staff account, with an owner-controlled availability flag. */
final class Staff extends User {
    final String businessName;
    boolean available;

    Staff(int id, String name, String email, String password, String businessName, boolean available) {
        super(id, name, email, password);
        this.businessName = businessName;
        this.available = available;
    }

    @Override
    String roleName() {
        return "Staff";
    }
}
