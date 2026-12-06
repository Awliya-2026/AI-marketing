package com.hackathon.bookingsystem.console;

/** Shared account data for the console application's role hierarchy. */
abstract class User {
    final int id;
    final String name;
    final String email;
    final String password;

    User(int id, String name, String email, String password) {
        this.id = id;
        this.name = name;
        this.email = email;
        this.password = password;
    }

    abstract String roleName();
}
