package com.hackathon.bookingsystem.entity;

import jakarta.persistence.*;

/**
 * Login account for a staff member (has a rank, e.g. Dentist / Nurse).
 * POLYMORPHISM: third subclass of User with its own dashboard behaviour.
 */
@Entity
@Table(name = "staff_accounts")
public class StaffAccount extends User {

    @ManyToOne
    @JoinColumn(name = "staff_id")
    private Staff staff;

    public StaffAccount() {
    }

    public StaffAccount(String fullName, String email, String passwordHash, Staff staff) {
        super(fullName, email, passwordHash);
        this.staff = staff;
    }

    @Override
    public String getDashboardSummary() {
        return "Staff schedule and appointments for " + getFullName() + " (" + getRank() + ")";
    }

    /** Rank comes from the linked Staff profile. */
    public String getRank() {
        return staff != null ? staff.getRole() : "Staff";
    }

    public Staff getStaff() {
        return staff;
    }

    public void setStaff(Staff staff) {
        this.staff = staff;
    }
}
