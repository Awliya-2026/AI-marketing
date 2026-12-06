package com.hackathon.bookingsystem.entity;

import jakarta.persistence.*;

import java.time.LocalDate;

/**
 * Staff leave report: a day a staff member cannot work (MC, family issue, ...).
 * Manager approves; once APPROVED the AI assignment skips this staff on this date.
 */
@Entity
public class StaffLeave {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long leaveId;

    @ManyToOne
    @JoinColumn(name = "staff_id", nullable = false)
    private Staff staff;

    @Column(nullable = false)
    private LocalDate date; // first day of leave

    private LocalDate endDate; // last day of leave (same as date for a single day)

    @Column(length = 500)
    private String reason;

    private String status = "PENDING"; // PENDING, APPROVED, REJECTED

    public Long getLeaveId() {
        return leaveId;
    }

    public Staff getStaff() {
        return staff;
    }

    public void setStaff(Staff staff) {
        this.staff = staff;
    }

    public LocalDate getEndDate() {
        return endDate;
    }

    public void setEndDate(LocalDate endDate) {
        this.endDate = endDate;
    }

    public LocalDate getDate() {
        return date;
    }

    public void setDate(LocalDate date) {
        this.date = date;
    }

    public String getReason() {
        return reason;
    }

    public void setReason(String reason) {
        this.reason = reason;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }
}
