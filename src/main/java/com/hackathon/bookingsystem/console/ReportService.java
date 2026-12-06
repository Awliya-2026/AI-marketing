package com.hackathon.bookingsystem.console;

import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.time.LocalDate;

/** Builds a business activity report and writes it to console-data/reports.txt. */
final class ReportService {
    Path writeBusinessReport(DataStore data, String businessName) throws IOException {
        Path directory = Path.of("console-data");
        Files.createDirectories(directory);
        Path report = directory.resolve("reports.txt");
        int bookingTotal = 0;
        int confirmed = 0;
        int completed = 0;
        int cancelled = 0;
        double revenue = 0;
        try (BufferedWriter writer = Files.newBufferedWriter(report, StandardOpenOption.CREATE,
                StandardOpenOption.TRUNCATE_EXISTING, StandardOpenOption.WRITE)) {
            writer.write("Business activity report: " + businessName);
            writer.newLine();
            writer.write("Generated: " + LocalDate.now());
            writer.newLine();
            writer.newLine();
            writer.write("Booking ID | Customer | Service | Start | Status | Amount");
            writer.newLine();
            for (int i = 0; i < data.bookingCount; i++) {
                Booking booking = data.bookings[i];
                Service service = data.serviceById(booking.serviceId);
                if (service == null || !service.businessName.equalsIgnoreCase(businessName)) continue;
                Customer customer = data.customerById(booking.customerId);
                String customerName = customer == null ? "unknown" : customer.name;
                writer.write(booking.id + " | " + customerName + " | " + service.name + " | "
                        + booking.start + " | " + booking.status + " | RM " + booking.total);
                writer.newLine();
                bookingTotal++;
                if (booking.status.equals("CONFIRMED")) confirmed++;
                if (booking.status.equals("COMPLETED")) {
                    completed++;
                    revenue += booking.total;
                }
                if (booking.status.equals("CANCELLED")) cancelled++;
            }
            writer.newLine();
            writer.write("Total bookings: " + bookingTotal);
            writer.newLine();
            writer.write("Confirmed: " + confirmed + " | Completed: " + completed
                    + " | Cancelled: " + cancelled);
            writer.newLine();
            writer.write("Completed-booking revenue: RM " + String.format("%.2f", revenue));
            writer.newLine();
            writer.write("Reviews:");
            writer.newLine();
            for (int i = 0; i < data.reviewCount; i++) {
                Review review = data.reviews[i];
                Booking booking = data.bookingById(review.bookingId);
                Service service = booking == null ? null : data.serviceById(booking.serviceId);
                if (service == null || !service.businessName.equalsIgnoreCase(businessName)) continue;
                writer.write("Booking " + review.bookingId + " | " + review.rating + "/5 | " + review.comment);
                writer.newLine();
            }
        }
        return report;
    }
}
