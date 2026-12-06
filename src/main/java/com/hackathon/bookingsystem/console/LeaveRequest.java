package com.hackathon.bookingsystem.console;

import java.time.LocalDate;

/** Staff leave request awaiting owner approval or rejection. */
final class LeaveRequest {
    final int id;
    final int staffId;
    final LocalDate date;
    final String reason;
    String status;

    LeaveRequest(int id, int staffId, LocalDate date, String reason, String status) {
        this.id = id;
        this.staffId = staffId;
        this.date = date;
        this.reason = reason;
        this.status = status;
    }
}
