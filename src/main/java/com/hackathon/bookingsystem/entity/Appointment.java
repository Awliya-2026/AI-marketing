package com.hackathon.bookingsystem.entity;

import jakarta.persistence.*;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.Duration;

@Entity
public class Appointment {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long appointmentId;

    private LocalDateTime bookingDateTime; // when the booking was made

    @Column(nullable = false)
    private LocalDate appointmentDate;

    @Column(nullable = false)
    private LocalTime startTime;

    private LocalTime endTime;

    private String status; // BOOKED, CANCELLED, COMPLETED, NO_SHOW

    private double totalPrice; // full amount for this booking (service price × nights/qty)

    @ManyToOne
    @JoinColumn(name = "customer_id", nullable = false)
    private Customer customer;

    @ManyToOne
    @JoinColumn(name = "service_id", nullable = false)
    private Service service; // FIX from review: appointment must reference the booked service

    @ManyToOne
    @JoinColumn(name = "staff_id")
    private Staff staff; // assigned staff member (owner assigns or auto-allocated)

    public Appointment() {
    }

    public Appointment(Customer customer, Service service, LocalDate appointmentDate, LocalTime startTime) {
        this.customer = customer;
        this.service = service;
        this.appointmentDate = appointmentDate;
        this.startTime = startTime;
        this.bookingDateTime = LocalDateTime.now();
        this.status = "BOOKED";
    }

    // --- helpers used by the polymorphic cancellation-fee logic ---

    public boolean isMoreThan24HoursAway() {
        LocalDateTime start = LocalDateTime.of(appointmentDate, startTime);
        return Duration.between(LocalDateTime.now(), start).toHours() > 24;
    }

    public boolean isMoreThan48HoursAway() {
        LocalDateTime start = LocalDateTime.of(appointmentDate, startTime);
        return Duration.between(LocalDateTime.now(), start).toHours() > 48;
    }

    public void cancel() {
        this.status = "CANCELLED";
    }

    public void reschedule(LocalDate newDate, LocalTime newTime) {
        this.appointmentDate = newDate;
        this.startTime = newTime;
        this.status = "BOOKED";
    }

    public Long getAppointmentId() {
        return appointmentId;
    }

    public LocalDateTime getBookingDateTime() {
        return bookingDateTime;
    }

    public LocalDate getAppointmentDate() {
        return appointmentDate;
    }

    public void setAppointmentDate(LocalDate appointmentDate) {
        this.appointmentDate = appointmentDate;
    }

    public LocalTime getStartTime() {
        return startTime;
    }

    public void setStartTime(LocalTime startTime) {
        this.startTime = startTime;
    }

    public LocalTime getEndTime() {
        return endTime;
    }

    public void setEndTime(LocalTime endTime) {
        this.endTime = endTime;
    }

    public double getTotalPrice() {
        return totalPrice;
    }

    public void setTotalPrice(double totalPrice) {
        this.totalPrice = totalPrice;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public Customer getCustomer() {
        return customer;
    }

    public void setCustomer(Customer customer) {
        this.customer = customer;
    }

    public Staff getStaff() {
        return staff;
    }

    public void setStaff(Staff staff) {
        this.staff = staff;
    }

    public Service getService() {
        return service;
    }

    public void setService(Service service) {
        this.service = service;
    }
}
