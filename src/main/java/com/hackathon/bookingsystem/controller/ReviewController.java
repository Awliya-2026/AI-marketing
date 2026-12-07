package com.hackathon.bookingsystem.controller;

import com.hackathon.bookingsystem.entity.Appointment;
import com.hackathon.bookingsystem.entity.Business;
import com.hackathon.bookingsystem.repository.AppointmentRepository;
import com.hackathon.bookingsystem.repository.BusinessRepository;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.*;
import java.util.stream.Collectors;

/**
 * Review endpoints: customers submit reviews for completed appointments,
 * owners view reviews for THEIR business only (business-scoped).
 */
@RestController
public class ReviewController {

    private final AppointmentRepository appointmentRepository;
    private final BusinessRepository businessRepository;

    // in-memory review store keyed by businessId (plain arrays would over-complicate the
    // frontend; reviews are demo data and reset on restart)
    private static final Map<Long, List<Map<String, Object>>> reviewsByBusiness = new HashMap<>();

    public ReviewController(AppointmentRepository appointmentRepository,
                            BusinessRepository businessRepository) {
        this.appointmentRepository = appointmentRepository;
        this.businessRepository = businessRepository;
    }

    /** Owner: view reviews for MY business only. */
    @GetMapping("/api/manager/reviews/{ownerId}")
    public ResponseEntity<?> myBusinessReviews(@PathVariable Long ownerId) {
        Business biz = businessRepository.findAll().stream()
                .filter(b -> b.getOwner() != null && b.getOwner().getUserId().equals(ownerId))
                .findFirst().orElse(null);
        if (biz == null) return ResponseEntity.status(404).body(Map.of("error", "No business for this owner"));
        List<Map<String, Object>> mine = reviewsByBusiness.getOrDefault(biz.getBusinessId(), new ArrayList<>());
        return ResponseEntity.ok(mine);
    }

    /** Owner-scoped helper used by the old loader too. */
    public static void addReview(Long businessId, Map<String, Object> review) {
        reviewsByBusiness.computeIfAbsent(businessId, k -> new ArrayList<>()).add(review);
    }

    /** Read-only view of the whole review store (used by TxtFileService export). */
    public static Map<Long, List<Map<String, Object>>> allReviews() {
        return reviewsByBusiness;
    }
}
