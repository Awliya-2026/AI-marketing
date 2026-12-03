package com.hackathon.bookingsystem.entity;

import jakarta.persistence.*;

import java.time.LocalDate;

/** A voucher claimed by a customer from a promotion (PromotionDistribution in UML). */
@Entity
@Table(name = "vouchers")
public class Voucher {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long voucherId;

    @Column(unique = true)
    private String code;

    private String title;

    @Column(length = 500)
    private String description;

    private double discountValue;

    private LocalDate expiryDate;

    private String status = "CLAIMED"; // CLAIMED, USED, EXPIRED

    private LocalDate redeemedAt; // set when used at booking (redeemedAt in UML)

    @ManyToOne
    @JoinColumn(name = "customer_id", nullable = false)
    private Customer customer;

    @ManyToOne
    @JoinColumn(name = "business_id")
    private Business business;

    public Long getVoucherId() {
        return voucherId;
    }

    public String getCode() {
        return code;
    }

    public void setCode(String code) {
        this.code = code;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public double getDiscountValue() {
        return discountValue;
    }

    public void setDiscountValue(double discountValue) {
        this.discountValue = discountValue;
    }

    public LocalDate getExpiryDate() {
        return expiryDate;
    }

    public void setExpiryDate(LocalDate expiryDate) {
        this.expiryDate = expiryDate;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public LocalDate getRedeemedAt() {
        return redeemedAt;
    }

    public void setRedeemedAt(LocalDate redeemedAt) {
        this.redeemedAt = redeemedAt;
    }

    public Customer getCustomer() {
        return customer;
    }

    public void setCustomer(Customer customer) {
        this.customer = customer;
    }

    public Business getBusiness() {
        return business;
    }

    public void setBusiness(Business business) {
        this.business = business;
    }
}
