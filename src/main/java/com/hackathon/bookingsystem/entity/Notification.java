package com.hackathon.bookingsystem.entity;

import jakarta.persistence.*;

import java.time.LocalDateTime;

/** In-app notification for business owners (new bookings, cancellations, reviews). */
@Entity
@Table(name = "owner_notifications")
public class Notification {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long notificationId;

    private String title;

    @Column(length = 1000)
    private String message;

    private String type; // BOOKING, CANCELLATION, REVIEW, SYSTEM

    private boolean isRead = false;

    private LocalDateTime createdAt;

    @ManyToOne
    @JoinColumn(name = "business_id", nullable = false)
    private Business business;

    public Notification() {
    }

    public Notification(Business business, String type, String title, String message) {
        this.business = business;
        this.type = type;
        this.title = title;
        this.message = message;
        this.createdAt = LocalDateTime.now();
        this.isRead = false;
    }

    public Long getNotificationId() {
        return notificationId;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getMessage() {
        return message;
    }

    public void setMessage(String message) {
        this.message = message;
    }

    public String getType() {
        return type;
    }

    public void setType(String type) {
        this.type = type;
    }

    public boolean isRead() {
        return isRead;
    }

    public void setRead(boolean read) {
        this.isRead = read;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public Business getBusiness() {
        return business;
    }
}
