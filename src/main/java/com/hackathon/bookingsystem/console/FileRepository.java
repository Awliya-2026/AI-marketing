package com.hackathon.bookingsystem.console;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.time.LocalDate;
import java.time.LocalDateTime;

/** Loads and saves plain-text application records under console-data/. */
final class FileRepository {
    private final Path directory = Path.of("console-data");

    void load(DataStore data) throws IOException {
        Files.createDirectories(directory);
        rows("customers.txt", fields -> data.add(new Customer(integer(fields, 0), fields[1], fields[2], fields[3])));
        rows("owners.txt", fields -> data.add(new BusinessOwner(integer(fields, 0), fields[1], fields[2], fields[3], fields[4])));
        rows("staff.txt", fields -> data.add(new Staff(integer(fields, 0), fields[1], fields[2], fields[3],
                fields[4], Boolean.parseBoolean(fields[5]))));
        rows("services.txt", fields -> {
            int id = integer(fields, 0);
            String business = fields[2];
            String name = fields[3];
            String category = fields[4];
            double price = Double.parseDouble(fields[5]);
            int duration = integer(fields, 6);
            Service service;
            switch (fields[1]) {
                case "DENTAL" -> service = new DentalService(id, business, name, category, price, duration);
                case "SALON" -> service = new SalonService(id, business, name, category, price, duration);
                case "HOTEL" -> service = new HotelService(id, business, name, category, price, duration);
                default -> throw new IllegalArgumentException("Unknown service type");
            }
            data.add(service);
        });
        rows("bookings.txt", fields -> data.add(new Booking(integer(fields, 0), integer(fields, 1),
                integer(fields, 2), integer(fields, 3), LocalDateTime.parse(fields[4]), fields[5],
                fields[6], Double.parseDouble(fields[7]))));
        rows("reviews.txt", fields -> data.add(new Review(integer(fields, 0), integer(fields, 1),
                integer(fields, 2), integer(fields, 3), fields[4])));
        rows("promotions.txt", fields -> data.add(new Promotion(integer(fields, 0), fields[1],
                fields[2], Double.parseDouble(fields[3]), Boolean.parseBoolean(fields[4]))));
        rows("leaves.txt", fields -> data.add(new LeaveRequest(integer(fields, 0), integer(fields, 1),
                LocalDate.parse(fields[2]), fields[3], fields[4])));
    }

    void save(DataStore data) throws IOException {
        Files.createDirectories(directory);
        try (BufferedWriter writer = writer("customers.txt")) {
            for (int i = 0; i < data.customerCount; i++) {
                Customer value = data.customers[i];
                line(writer, value.id, value.name, value.email, value.password);
            }
        }
        try (BufferedWriter writer = writer("owners.txt")) {
            for (int i = 0; i < data.ownerCount; i++) {
                BusinessOwner value = data.owners[i];
                line(writer, value.id, value.name, value.email, value.password, value.businessName);
            }
        }
        try (BufferedWriter writer = writer("staff.txt")) {
            for (int i = 0; i < data.staffCount; i++) {
                Staff value = data.staff[i];
                line(writer, value.id, value.name, value.email, value.password, value.businessName, value.available);
            }
        }
        try (BufferedWriter writer = writer("services.txt")) {
            for (int i = 0; i < data.serviceCount; i++) {
                Service value = data.services[i];
                line(writer, value.id, value.typeName(), value.businessName, value.name, value.category,
                        value.price, value.durationMinutes);
            }
        }
        try (BufferedWriter writer = writer("bookings.txt")) {
            for (int i = 0; i < data.bookingCount; i++) {
                Booking value = data.bookings[i];
                line(writer, value.id, value.customerId, value.serviceId, value.staffId, value.start,
                        value.status, value.promotionCode, value.total);
            }
        }
        try (BufferedWriter writer = writer("reviews.txt")) {
            for (int i = 0; i < data.reviewCount; i++) {
                Review value = data.reviews[i];
                line(writer, value.id, value.bookingId, value.customerId, value.rating, value.comment);
            }
        }
        try (BufferedWriter writer = writer("promotions.txt")) {
            for (int i = 0; i < data.promotionCount; i++) {
                Promotion value = data.promotions[i];
                line(writer, value.id, value.businessName, value.code, value.percent, value.active);
            }
        }
        try (BufferedWriter writer = writer("leaves.txt")) {
            for (int i = 0; i < data.leaveRequestCount; i++) {
                LeaveRequest value = data.leaveRequests[i];
                line(writer, value.id, value.staffId, value.date, value.reason, value.status);
            }
        }
    }

    private void rows(String filename, RowLoader loader) throws IOException {
        Path file = directory.resolve(filename);
        if (!Files.exists(file)) return;
        try (BufferedReader reader = Files.newBufferedReader(file)) {
            String row;
            int lineNumber = 0;
            while ((row = reader.readLine()) != null) {
                lineNumber++;
                if (row.isBlank()) continue;
                try {
                    loader.load(row.split("\\|", -1));
                } catch (RuntimeException exception) {
                    throw new IOException("Invalid record in " + filename + " line " + lineNumber
                            + ": " + exception.getMessage(), exception);
                }
            }
        }
    }

    private BufferedWriter writer(String filename) throws IOException {
        return Files.newBufferedWriter(directory.resolve(filename), StandardOpenOption.CREATE,
                StandardOpenOption.TRUNCATE_EXISTING, StandardOpenOption.WRITE);
    }

    private void line(BufferedWriter writer, Object... fields) throws IOException {
        for (int i = 0; i < fields.length; i++) {
            if (i > 0) writer.write('|');
            writer.write(DataStore.clean(String.valueOf(fields[i])));
        }
        writer.newLine();
    }

    private int integer(String[] fields, int index) {
        return Integer.parseInt(fields[index]);
    }

    @FunctionalInterface
    private interface RowLoader {
        void load(String[] fields);
    }
}
