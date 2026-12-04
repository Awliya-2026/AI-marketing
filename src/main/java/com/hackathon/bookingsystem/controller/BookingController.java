package com.hackathon.bookingsystem.controller;

import com.hackathon.bookingsystem.entity.Appointment;
import com.hackathon.bookingsystem.service.BookingService;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/bookings")
public class BookingController {

    private final BookingService bookingService;

    public BookingController(BookingService bookingService) {
        this.bookingService = bookingService;
    }

    public record CreateBookingRequest(Long customerId, Long serviceId,
                                       @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
                                       @DateTimeFormat(iso = DateTimeFormat.ISO.TIME) LocalTime time) {
    }

    @PostMapping
    public ResponseEntity<?> createBooking(@RequestBody CreateBookingRequest req) {
        try {
            Appointment a = bookingService.createBooking(req.customerId(), req.serviceId(), req.date(), req.time());
            return ResponseEntity.ok(a);
        } catch (com.hackathon.bookingsystem.exception.DoubleBookingException e) {
            return ResponseEntity.status(409).body(Map.of("error", e.getMessage())); // slot taken (custom exception caught)
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }

    @GetMapping("/customer/{customerId}")
    public List<Appointment> customerBookings(@PathVariable Long customerId) {
        return bookingService.getCustomerBookings(customerId);
    }

    @GetMapping("/business/{businessId}")
    public List<Appointment> businessBookings(@PathVariable Long businessId) {
        return bookingService.getBusinessBookings(businessId);
    }

    /** Returns the polymorphic cancellation fee in the response. */
    @DeleteMapping("/{appointmentId}")
    public ResponseEntity<?> cancelBooking(@PathVariable Long appointmentId) {
        try {
            double fee = bookingService.cancelBooking(appointmentId);
            return ResponseEntity.ok(Map.of("cancelled", true, "cancellationFee", fee));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }
}
