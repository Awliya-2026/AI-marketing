package com.hackathon.bookingsystem.console;

/** Customer account that can book and review services. */
final class Customer extends User {
    Customer(int id, String name, String email, String password) {
        super(id, name, email, password);
    }

    @Override
    String roleName() {
        return "Customer";
    }
}
