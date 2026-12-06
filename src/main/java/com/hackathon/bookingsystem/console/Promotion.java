package com.hackathon.bookingsystem.console;

/** Percentage promotion that can be applied when booking a matching business. */
final class Promotion {
    final int id;
    final String businessName;
    final String code;
    final double percent;
    boolean active;

    Promotion(int id, String businessName, String code, double percent, boolean active) {
        this.id = id;
        this.businessName = businessName;
        this.code = code;
        this.percent = percent;
        this.active = active;
    }
}
