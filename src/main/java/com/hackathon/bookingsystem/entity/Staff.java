package com.hackathon.bookingsystem.entity;

import jakarta.persistence.*;

@Entity
public class Staff {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long staffId;

    @Column(nullable = false)
    private String staffName;

    private String role; // e.g. "Dentist", "Hair Stylist", "Receptionist"

    private String status = "ACTIVE";

    @ManyToOne
    @JoinColumn(name = "business_id")
    private Business business;

    public Staff() {
    }

    public Staff(String staffName, String role) {
        this.staffName = staffName;
        this.role = role;
    }

    public Long getStaffId() {
        return staffId;
    }

    public String getStaffName() {
        return staffName;
    }

    public void setStaffName(String staffName) {
        this.staffName = staffName;
    }

    public String getRole() {
        return role;
    }

    public void setRole(String role) {
        this.role = role;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public Business getBusiness() {
        return business;
    }

    public void setBusiness(Business business) {
        this.business = business;
    }
}
