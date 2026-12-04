package com.hackathon.bookingsystem.service;

import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.FileReader;
import java.io.FileWriter;
import java.io.IOException;

/**
 * REQUIREMENT DEMONSTRATION CLASS:
 * - Plain arrays with counters (no Java Collections used in this class)
 * - Data saved to and reloaded from a text file (data/stats.txt)
 *
 * It tracks daily booking counts using parallel plain arrays and persists
 * them across restarts via its own file I/O, complementing the H2 database.
 */
@Component
public class BookingStatsStore implements CommandLineRunner {

    // ----- plain arrays with counters -----
    private static final int MAX_DAYS = 400;
    private final String[] dates = new String[MAX_DAYS];   // parallel arrays:
    private final int[] counts = new int[MAX_DAYS];        // index i = one day
    private int dayCounter = 0;                            // number of used slots

    private static final String FILE_PATH = "data/stats.txt";

    @Override
    public void run(String... args) {
        // reload previously saved data from file on startup
        loadFromFile();
        System.out.println("[BookingStatsStore] loaded " + dayCounter + " day(s) of stats from " + FILE_PATH);
    }

    /** Record one booking for a given date (array + counter update). */
    public synchronized void recordBooking(String date) {
        // linear search for existing day (plain array traversal)
        for (int i = 0; i < dayCounter; i++) {
            if (dates[i].equals(date)) {
                counts[i] = counts[i] + 1;
                saveToFile();
                return;
            }
        }
        // new day: append if capacity allows
        if (dayCounter < MAX_DAYS) {
            dates[dayCounter] = date;
            counts[dayCounter] = 1;
            dayCounter++;
            saveToFile();
        }
    }

    /** Total bookings across all recorded days (counter-driven sum). */
    public synchronized int totalBookings() {
        int total = 0;
        for (int i = 0; i < dayCounter; i++) {
            total += counts[i];
        }
        return total;
    }

    /** Peak day: plain-array scan for the maximum count. */
    public synchronized String peakDay() {
        if (dayCounter == 0) return "no data";
        int maxIndex = 0;
        for (int i = 1; i < dayCounter; i++) {
            if (counts[i] > counts[maxIndex]) maxIndex = i;
        }
        return dates[maxIndex] + " (" + counts[maxIndex] + " bookings)";
    }

    /** Bookings on a specific date, or 0. */
    public synchronized int bookingsOn(String date) {
        for (int i = 0; i < dayCounter; i++) {
            if (dates[i].equals(date)) return counts[i];
        }
        return 0;
    }

    // ----- file save / reload (own I/O, no Collections) -----

    private synchronized void saveToFile() {
        try (BufferedWriter writer = new BufferedWriter(new FileWriter(FILE_PATH))) {
            for (int i = 0; i < dayCounter; i++) {
                writer.write(dates[i] + "," + counts[i]);
                writer.newLine();
            }
        } catch (IOException e) {
            System.out.println("[BookingStatsStore] save failed: " + e.getMessage());
        }
    }

    private synchronized void loadFromFile() {
        try (BufferedReader reader = new BufferedReader(new FileReader(FILE_PATH))) {
            String line;
            dayCounter = 0; // start empty, refill from file
            while ((line = reader.readLine()) != null) {
                int comma = line.indexOf(',');
                if (comma < 0 || dayCounter >= MAX_DAYS) continue;
                String date = line.substring(0, comma).trim();
                int count = Integer.parseInt(line.substring(comma + 1).trim());
                dates[dayCounter] = date;
                counts[dayCounter] = count;
                dayCounter++;
            }
        } catch (IOException e) {
            System.out.println("[BookingStatsStore] no previous stats file — starting fresh");
        }
    }
}
