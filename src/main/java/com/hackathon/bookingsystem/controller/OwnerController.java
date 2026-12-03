package com.hackathon.bookingsystem.controller;

import com.hackathon.bookingsystem.entity.Appointment;
import com.hackathon.bookingsystem.entity.Business;
import com.hackathon.bookingsystem.entity.DentalService;
import com.hackathon.bookingsystem.entity.HotelService;
import com.hackathon.bookingsystem.entity.SalonService;
import com.hackathon.bookingsystem.entity.Service;
import com.hackathon.bookingsystem.repository.AppointmentRepository;
import com.hackathon.bookingsystem.repository.BusinessRepository;
import com.hackathon.bookingsystem.repository.ServiceRepository;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/**
 * Business-owner dashboard endpoints: view and manage incoming bookings,
 * manage services (polymorphic subclasses created by category) and profile.
 */
@RestController
@RequestMapping("/api/owner")
public class OwnerController {

    private final BusinessRepository businessRepository;
    private final ServiceRepository serviceRepository;
    private final AppointmentRepository appointmentRepository;

    public OwnerController(BusinessRepository businessRepository,
                           ServiceRepository serviceRepository,
                           AppointmentRepository appointmentRepository) {
        this.businessRepository = businessRepository;
        this.serviceRepository = serviceRepository;
        this.appointmentRepository = appointmentRepository;
    }

    // ---------- business profile ----------

    public record BusinessRequest(Long ownerId, String name, String description,
                                  String address, String contactNumber) {
    }

    @GetMapping("/business/{ownerId}")
    public ResponseEntity<?> getMyBusiness(@PathVariable Long ownerId) {
        List<Business> mine = businessRepository.findAll().stream()
                .filter(b -> b.getOwner() != null && b.getOwner().getUserId().equals(ownerId))
                .toList();
        return mine.isEmpty()
                ? ResponseEntity.status(404).body(Map.of("error", "No business registered for this owner"))
                : ResponseEntity.ok(mine.get(0));
    }

    @PutMapping("/business")
    public ResponseEntity<?> updateBusiness(@RequestBody BusinessRequest req) {
        List<Business> mine = businessRepository.findAll().stream()
                .filter(b -> b.getOwner() != null && b.getOwner().getUserId().equals(req.ownerId()))
                .toList();
        if (mine.isEmpty()) return ResponseEntity.badRequest().body(Map.of("error", "No business for this owner"));
        Business b = mine.get(0);
        b.updateBusinessDetails(req.name(), req.description(), req.address(), req.contactNumber());
        return ResponseEntity.ok(businessRepository.save(b));
    }

    // ---------- services ----------

    public record ServiceRequest(Long businessId, String serviceName, String description,
                                 double price, String category) {
    }

    @GetMapping("/services/{businessId}")
    public List<Service> myServices(@PathVariable Long businessId) {
        return serviceRepository.findByBusinessBusinessId(businessId);
    }

    /** Category decides the subclass — POLYMORPHISM at work: DENTAL | SALON | HOTEL */
    @PostMapping("/services")
    public ResponseEntity<?> addService(@RequestBody ServiceRequest req) {
        Business business = businessRepository.findById(req.businessId()).orElse(null);
        if (business == null) return ResponseEntity.badRequest().body(Map.of("error", "Business not found"));

        Service service = switch (req.category().toUpperCase()) {
            case "DENTAL" -> new DentalService(req.serviceName(), req.description(), req.price());
            case "SALON" -> new SalonService(req.serviceName(), req.description(), req.price());
            case "HOTEL" -> new HotelService(req.serviceName(), req.description(), req.price());
            default -> null;
        };
        if (service == null) return ResponseEntity.badRequest().body(Map.of("error", "Unknown category"));
        service.setBusiness(business);
        return ResponseEntity.ok(serviceRepository.save(service));
    }

    @PutMapping("/services/{serviceId}")
    public ResponseEntity<?> updateService(@PathVariable Long serviceId, @RequestBody Map<String, Object> body) {
        Service service = serviceRepository.findById(serviceId).orElse(null);
        if (service == null) return ResponseEntity.badRequest().body(Map.of("error", "Service not found"));
        if (body.get("serviceName") != null) service.setServiceName((String) body.get("serviceName"));
        if (body.get("description") != null) service.setDescription((String) body.get("description"));
        if (body.get("price") != null) service.setPrice(Double.parseDouble(body.get("price").toString()));
        if (body.get("status") != null) service.setStatus((String) body.get("status"));
        return ResponseEntity.ok(serviceRepository.save(service));
    }

    @DeleteMapping("/services/{serviceId}")
    public ResponseEntity<?> deleteService(@PathVariable Long serviceId) {
        serviceRepository.deleteById(serviceId);
        return ResponseEntity.ok(Map.of("deleted", true));
    }

    // ---------- incoming bookings ----------

    @GetMapping("/bookings/{businessId}")
    public List<Appointment> businessBookings(@PathVariable Long businessId) {
        return appointmentRepository.findByServiceBusinessBusinessId(businessId);
    }

    public record StatusRequest(String status) {
    }

    /** Owner marks a booking COMPLETED or NO_SHOW after the appointment. */
    @PutMapping("/bookings/{appointmentId}/status")
    public ResponseEntity<?> updateBookingStatus(@PathVariable Long appointmentId, @RequestBody StatusRequest req) {
        Appointment a = appointmentRepository.findById(appointmentId).orElse(null);
        if (a == null) return ResponseEntity.badRequest().body(Map.of("error", "Appointment not found"));
        String status = req.status().toUpperCase();
        if (!List.of("COMPLETED", "NO_SHOW", "BOOKED", "CANCELLED").contains(status)) {
            return ResponseEntity.badRequest().body(Map.of("error", "Invalid status"));
        }
        a.setStatus(status);
        return ResponseEntity.ok(appointmentRepository.save(a));
    }
}
