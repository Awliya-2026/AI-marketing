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

    // structured weekly schedule (drives slot generation; operatingHours is generated from these for display)
    /** comma-separated operating days, e.g. "MONDAY,TUESDAY,WEDNESDAY" (empty = every day) */
    @Column(length = 200)
    private String openDays;

    /** daily opening time on operating days */
    private java.time.LocalTime dayStartTime;

    /** daily closing time on operating days */
    private java.time.LocalTime dayEndTime;

    /** comma-separated half days, e.g. "SATURDAY" — open but with a different start or end time */
    @Column(length = 200)
    private String halfDays;

    /** closing time on half days (close-early); null = use dayEndTime */
    private java.time.LocalTime halfDayEndTime;

    /** opening time on half days (start-late); null = use dayStartTime */
    private java.time.LocalTime halfDayStartTime;

    // daily break window (e.g. lunch 1:00 PM-2:00 PM); no slots generated inside it
    private java.time.LocalTime breakStart;
    private java.time.LocalTime breakEnd; // e.g. "Mon-Fri 9:00 AM-6:00 PM, Sat 10:00 AM-2:00 PM"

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

    public String getOpenDays() { return openDays; }
    public void setOpenDays(String openDays) { this.openDays = openDays; }
    public java.time.LocalTime getDayStartTime() { return dayStartTime; }
    public void setDayStartTime(java.time.LocalTime t) { this.dayStartTime = t; }
    public java.time.LocalTime getDayEndTime() { return dayEndTime; }
    public void setDayEndTime(java.time.LocalTime t) { this.dayEndTime = t; }
    public String getHalfDays() { return halfDays; }
    public void setHalfDays(String halfDays) { this.halfDays = halfDays; }
    public java.time.LocalTime getHalfDayEndTime() { return halfDayEndTime; }
    public void setHalfDayEndTime(java.time.LocalTime t) { this.halfDayEndTime = t; }
    public java.time.LocalTime getHalfDayStartTime() { return halfDayStartTime; }
    public void setHalfDayStartTime(java.time.LocalTime t) { this.halfDayStartTime = t; }

    /** Rebuilds the display string from the structured schedule fields. */
    public void regenerateOperatingHours() {
        java.time.format.DateTimeFormatter f = java.time.format.DateTimeFormatter.ofPattern("HH:mm");
        StringBuilder sb = new StringBuilder();
        String[] names = {"MONDAY","TUESDAY","WEDNESDAY","THURSDAY","FRIDAY","SATURDAY","SUNDAY"};
        String[] open = openDays == null || openDays.isBlank() ? names : openDays.split(",");
        java.util.Set<String> half = new java.util.HashSet<>();
        if (halfDays != null && !halfDays.isBlank()) for (String d : halfDays.split(",")) half.add(d.trim());
        for (String day : names) {
            if (sb.length() > 0) sb.append(", ");
            if (!java.util.Arrays.asList(open).contains(day)) {
                sb.append(cap(day)).append(" Closed");
            } else if (half.contains(day)) {
                java.time.LocalTime s = halfDayStartTime != null ? halfDayStartTime : dayStartTime;
                java.time.LocalTime e = halfDayEndTime != null ? halfDayEndTime : dayEndTime;
                sb.append(cap(day)).append(" ").append(s == null ? "09:00" : s.format(f)).append("-").append(e == null ? "18:00" : e.format(f));
            } else {
                sb.append(cap(day)).append(" ").append(dayStartTime == null ? "09:00" : dayStartTime.format(f)).append("-").append(dayEndTime == null ? "18:00" : dayEndTime.format(f));
            }
        }
        this.operatingHours = sb.toString();
    }

    private static String cap(String s) {
        return s == null || s.isEmpty() ? s : s.substring(0, 1).toUpperCase() + s.substring(1).toLowerCase();
    }
}
