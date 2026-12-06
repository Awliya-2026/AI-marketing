package com.hackathon.bookingsystem.entity;

import jakarta.persistence.*;

/**
 * Abstract service offered by a business.
 *
 * POLYMORPHISM REQUIREMENT: subclasses override calculateCancellationFee()
 * and getSlotDurationMinutes() with category-specific behaviour.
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

    /** Category-specific cancellation fee, e.g. hotels charge more closer to the date. */
    public abstract double calculateCancellationFee(Appointment appointment);

    /** Category-specific slot length in minutes, e.g. dental cleaning vs hotel night. */
    public abstract int getSlotDurationMinutes();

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

    public Business getBusiness() {
        return business;
    }

    public void setBusiness(Business business) {
        this.business = business;
    }
}
