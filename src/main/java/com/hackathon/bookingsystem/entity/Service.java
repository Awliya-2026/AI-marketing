package com.hackathon.bookingsystem.entity;

import jakarta.persistence.*;

/**
 * Abstract service offered by a business.
 *
 * POLYMORPHISM REQUIREMENT: subclasses override calculateCancellationFee()
 * with policy-specific behaviour. The {@link #policy} field records which
 * subclass each row belongs to, so data files can rehydrate the right type.
 */
@Entity
@Inheritance(strategy = InheritanceType.JOINED)
public abstract class Service {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long serviceId;

    @Column(nullable = false)
    private String serviceName;

    private String description;

    @Column(nullable = false)
    private double price;

    private String status = "ACTIVE";

    @Column(length = 1000)
    private String imageUrl; // picture for customer reference

    // ---- cancellation policy: selects the subclass (Strict / Lenient / Strictest) ----
    /** STRICT | LENIENT | STRICTEST — independent of the business's industry. */
    private String policy = "LENIENT";

    // ---- manager-configurable schedule (set via Services page or AI generator) ----
    /** Length of one slot in minutes (default 60). */
    private int slotDuration = 60;

    /** First slot start time (default 09:00; hotel check-in style times allowed). */
    private java.time.LocalTime slotStartTime = java.time.LocalTime.of(9, 0);

    /** Operating window end for this service (default 18:00). */
    private java.time.LocalTime slotEndTime = java.time.LocalTime.of(18, 0);

    /** true for hotel/car-rental style: one booking covers multiple days. */
    private boolean multiDayAllowed = false;

    /** maximum days one booking may cover when multiDayAllowed (0 = unlimited). */
    private int multiDayLimit = 0;

    @ManyToOne
    @JoinColumn(name = "business_id")
    private Business business;

    public Service() {
    }

    protected Service(String serviceName, String description, double price) {
        this.serviceName = serviceName;
        this.description = description;
        this.price = price;
    }

    /** Policy-specific cancellation fee (strict 50% / lenient RM10 / strictest full charge). */
    public abstract double calculateCancellationFee(Appointment appointment);

    /** Slot length in minutes — from the manager-configured schedule (default 60). */
    public int getSlotDurationMinutes() {
        return slotDuration > 0 ? slotDuration : 60;
    }

    public Long getServiceId() {
        return serviceId;
    }

    public String getServiceName() {
        return serviceName;
    }

    public void setServiceName(String serviceName) {
        this.serviceName = serviceName;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public double getPrice() {
        return price;
    }

    public void setPrice(double price) {
        this.price = price;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public String getImageUrl() {
        return imageUrl;
    }

    public void setImageUrl(String imageUrl) {
        this.imageUrl = imageUrl;
    }

    public String getPolicy() { return policy; }
    public void setPolicy(String policy) { this.policy = policy; }

    public Business getBusiness() {
        return business;
    }

    public void setBusiness(Business business) {
        this.business = business;
    }

    public int getSlotDuration() { return slotDuration; }
    public void setSlotDuration(int slotDuration) { this.slotDuration = slotDuration; }
    public java.time.LocalTime getSlotStartTime() { return slotStartTime; }
    public void setSlotStartTime(java.time.LocalTime t) { this.slotStartTime = t; }
    public java.time.LocalTime getSlotEndTime() { return slotEndTime; }
    public void setSlotEndTime(java.time.LocalTime t) { this.slotEndTime = t; }
    public boolean isMultiDayAllowed() { return multiDayAllowed; }
    public void setMultiDayAllowed(boolean b) { this.multiDayAllowed = b; }
    public int getMultiDayLimit() { return multiDayLimit; }
    public void setMultiDayLimit(int n) { this.multiDayLimit = n; }
}
