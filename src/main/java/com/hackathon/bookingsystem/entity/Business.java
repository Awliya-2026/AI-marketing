package com.hackathon.bookingsystem.entity;

import jakarta.persistence.*;

import java.util.ArrayList;
import java.util.List;

@Entity
public class Business {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long businessId;

    @Column(nullable = false)
    private String businessName;

    private String description;

    private String address;

    private String contactNumber;

    private String businessCategory; // DENTAL, SALON, HOTEL, ...

    private String status = "OPEN";

    private double monthlySalesTarget;

    @Column(length = 500)
    private String aboutUs;

    private String operatingHours;

    // daily break window (e.g. lunch 13:00-14:00); no slots generated inside it
    private java.time.LocalTime breakStart;
    private java.time.LocalTime breakEnd; // e.g. "Mon-Fri 9:00-18:00, Sat 10:00-14:00"

    @Column(length = 1000)
    private String imageUrl; // shown to customers in browse

    @ManyToOne
    @JoinColumn(name = "owner_id")
    private BusinessOwner owner;

    @OneToMany(mappedBy = "business", cascade = CascadeType.ALL)
    @com.fasterxml.jackson.annotation.JsonIgnore
    private List<Service> services = new ArrayList<>();

    public Business() {
    }

    public Business(String businessName, String businessCategory) {
        this.businessName = businessName;
        this.businessCategory = businessCategory;
    }

    public void updateBusinessDetails(String name, String description, String address, String contactNumber) {
        if (name != null) this.businessName = name;
        if (description != null) this.description = description;
        if (address != null) this.address = address;
        if (contactNumber != null) this.contactNumber = contactNumber;
    }

    public Long getBusinessId() {
        return businessId;
    }

    public String getBusinessName() {
        return businessName;
    }

    public void setBusinessName(String businessName) {
        this.businessName = businessName;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public String getAddress() {
        return address;
    }

    public void setAddress(String address) {
        this.address = address;
    }

    public String getContactNumber() {
        return contactNumber;
    }

    public void setContactNumber(String contactNumber) {
        this.contactNumber = contactNumber;
    }

    public String getBusinessCategory() {
        return businessCategory;
    }

    public void setBusinessCategory(String businessCategory) {
        this.businessCategory = businessCategory;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public double getMonthlySalesTarget() {
        return monthlySalesTarget;
    }

    public void setMonthlySalesTarget(double monthlySalesTarget) {
        this.monthlySalesTarget = monthlySalesTarget;
    }

    public String getAboutUs() {
        return aboutUs;
    }

    public void setAboutUs(String aboutUs) {
        this.aboutUs = aboutUs;
    }

    public String getImageUrl() {
        return imageUrl;
    }

    public void setImageUrl(String imageUrl) {
        this.imageUrl = imageUrl;
    }

    public String getOperatingHours() {
        return operatingHours;
    }

    public void setOperatingHours(String operatingHours) {
        this.operatingHours = operatingHours;
    }

    public BusinessOwner getOwner() {
        return owner;
    }

    public void setOwner(BusinessOwner owner) {
        this.owner = owner;
    }

    public List<Service> getServices() {
        return services;
    }

    public void setServices(List<Service> services) {
        this.services = services;
    }

    public java.time.LocalTime getBreakStart() { return breakStart; }
    public void setBreakStart(java.time.LocalTime breakStart) { this.breakStart = breakStart; }
    public java.time.LocalTime getBreakEnd() { return breakEnd; }
    public void setBreakEnd(java.time.LocalTime breakEnd) { this.breakEnd = breakEnd; }
}
