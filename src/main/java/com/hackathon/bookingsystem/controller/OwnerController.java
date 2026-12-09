package com.hackathon.bookingsystem.controller;

import com.hackathon.bookingsystem.entity.Appointment;
import com.hackathon.bookingsystem.entity.Business;
import com.hackathon.bookingsystem.entity.StrictService;
import com.hackathon.bookingsystem.entity.StrictestService;
import com.hackathon.bookingsystem.entity.LenientService;
import com.hackathon.bookingsystem.entity.Service;
import com.hackathon.bookingsystem.repository.AppointmentRepository;
import com.hackathon.bookingsystem.repository.BusinessRepository;
import com.hackathon.bookingsystem.repository.ServiceRepository;
import com.hackathon.bookingsystem.repository.StaffRepository;
import com.hackathon.bookingsystem.exception.SlotNotFinishedException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;
import java.util.Map;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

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
    private final com.hackathon.bookingsystem.repository.PromotionRepository promotionRepository;
    private final StaffRepository staffRepository;
    private final com.hackathon.bookingsystem.repository.UserRepository userRepository;
    private final com.hackathon.bookingsystem.repository.StaffLeaveRepository staffLeaveRepository;

    @Value("${app.ai.base-url}")
    private String baseUrl;

    @Value("${app.ai.api-key}")
    private String apiKey;

    @Value("${app.ai.model}")
    private String model;

    private final ObjectMapper json = new ObjectMapper();
    private final HttpClient http = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(15))
            .build();

    public OwnerController(BusinessRepository businessRepository,
                           ServiceRepository serviceRepository,
                           AppointmentRepository appointmentRepository,
                           com.hackathon.bookingsystem.repository.PromotionRepository promotionRepository,
                           StaffRepository staffRepository,
                           com.hackathon.bookingsystem.repository.UserRepository userRepository,
                           com.hackathon.bookingsystem.repository.StaffLeaveRepository staffLeaveRepository) {
        this.businessRepository = businessRepository;
        this.serviceRepository = serviceRepository;
        this.appointmentRepository = appointmentRepository;
        this.promotionRepository = promotionRepository;
        this.staffRepository = staffRepository;
        this.userRepository = userRepository;
        this.staffLeaveRepository = staffLeaveRepository;
    }

    // ---------- business profile ----------

    public record BusinessRequest(Long ownerId, String name, String description,
                                  String address, String contactNumber, String operatingHours,
                                  String openDays, String dayStartTime, String dayEndTime,
                                  String halfDays, String halfDayStartTime, String halfDayEndTime,
                                  String breakStart, String breakEnd,
                                  String aboutUs, String imageUrl) {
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
        if (req.operatingHours() != null) b.setOperatingHours(req.operatingHours());
        // structured weekly schedule (drives slot generation)
        if (req.openDays() != null) b.setOpenDays(req.openDays().isBlank() ? null : req.openDays());
        if (req.halfDays() != null) b.setHalfDays(req.halfDays().isBlank() ? null : req.halfDays());
        try {
            b.setDayStartTime(parseTime(req.dayStartTime()));
            b.setDayEndTime(parseTime(req.dayEndTime()));
            b.setHalfDayStartTime(parseTime(req.halfDayStartTime()));
            b.setHalfDayEndTime(parseTime(req.halfDayEndTime()));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of("error", "Invalid time format (use HH:MM)"));
        }
        b.regenerateOperatingHours(); // keep the display string in sync
        // break window (dAILY lunch break — slots overlapping it are not offered)
        try {
            b.setBreakStart(req.breakStart() == null || req.breakStart().isBlank() ? null : java.time.LocalTime.parse(req.breakStart()));
            b.setBreakEnd(req.breakEnd() == null || req.breakEnd().isBlank() ? null : java.time.LocalTime.parse(req.breakEnd()));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of("error", "Invalid break time format (use HH:MM)"));
        }
        if (req.aboutUs() != null) b.setAboutUs(req.aboutUs());
        if (req.imageUrl() != null) b.setImageUrl(req.imageUrl());
        return ResponseEntity.ok(businessRepository.save(b));
    }

    /** Staff list for the dashboard filters. */
    @GetMapping("/staff/{businessId}")
    public List<com.hackathon.bookingsystem.entity.Staff> staff(@PathVariable Long businessId) {
        return staffRepository.findByBusinessBusinessId(businessId);
    }

    // ---------- services ----------

    public record ServiceRequest(Long businessId, String serviceName, String description,
                                 double price, String policy, String imageUrl) {
    }

    @GetMapping("/services/{businessId}")
    public List<Service> myServices(@PathVariable Long businessId) {
        return serviceRepository.findByBusinessBusinessId(businessId);
    }

    /** Policy decides the subclass — POLYMORPHISM at work: STRICT | LENIENT | STRICTEST */
    @PostMapping("/services")
    public ResponseEntity<?> addService(@RequestBody ServiceRequest req) {
        Business business = businessRepository.findById(req.businessId()).orElse(null);
        if (business == null) return ResponseEntity.badRequest().body(Map.of("error", "Business not found"));

        String policy = req.policy() == null ? "LENIENT" : req.policy().toUpperCase();
        Service service = switch (policy) {
            case "STRICT" -> new StrictService(req.serviceName(), req.description(), req.price());
            case "STRICTEST" -> new StrictestService(req.serviceName(), req.description(), req.price());
            case "LENIENT" -> new LenientService(req.serviceName(), req.description(), req.price());
            default -> null;
        };
        if (service == null) return ResponseEntity.badRequest().body(Map.of("error", "Unknown policy"));
        if (req.imageUrl() != null && !req.imageUrl().isBlank()) service.setImageUrl(req.imageUrl());
        service.setPolicy(policy);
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

    // ---------- staff assignment & rescheduling (manager tools) ----------

    public record AssignRequest(Long staffId) {
    }

    private static java.time.LocalTime parseTime(String s) {
        return s == null || s.isBlank() ? null : java.time.LocalTime.parse(s);
    }

    /** true if this staff has an APPROVED leave covering the given date. */
    private boolean onApprovedLeave(Long staffId, LocalDate date) {
        return staffLeaveRepository.findByStaffStaffId(staffId).stream()
                .filter(l -> "APPROVED".equals(l.getStatus()))
                .anyMatch(l -> !date.isBefore(l.getDate())
                        && (l.getEndDate() == null || !date.isAfter(l.getEndDate())));
    }

    /**
     * Staff of one business who are NOT on approved leave on the given date —
     * used by the assign dialog so staff on leave never appear as assignable.
     */
    @GetMapping("/staff-available")
    public List<Map<String, Object>> availableStaff(@RequestParam Long businessId, @RequestParam String date) {
        LocalDate d = LocalDate.parse(date);
        return staffRepository.findByBusinessBusinessId(businessId).stream()
                .filter(s -> !onApprovedLeave(s.getStaffId(), d))
                .map(s -> Map.<String, Object>of(
                        "staffId", s.getStaffId(),
                        "staffName", s.getStaffName(),
                        "role", s.getRole() == null ? "" : s.getRole()))
                .toList();
    }

    /** Assign (or reassign) which staff takes charge of a booking. */
    @PutMapping("/bookings/{appointmentId}/assign")
    public ResponseEntity<?> assignStaff(@PathVariable Long appointmentId, @RequestBody AssignRequest req) {
        Appointment a = appointmentRepository.findById(appointmentId).orElse(null);
        if (a == null) return ResponseEntity.badRequest().body(Map.of("error", "Appointment not found"));
        if (req.staffId() == null) {
            a.setStaff(null); // unassign
        } else {
            com.hackathon.bookingsystem.entity.Staff staff = staffRepository.findById(req.staffId()).orElse(null);
            if (staff == null) return ResponseEntity.badRequest().body(Map.of("error", "Staff not found"));
            // staff on APPROVED leave that day cannot take the booking
            if (onApprovedLeave(staff.getStaffId(), a.getAppointmentDate())) {
                return ResponseEntity.status(409).body(Map.of("error",
                        staff.getStaffName() + " is on approved leave on " + a.getAppointmentDate()
                        + ". Pick another staff member or reschedule the booking."));
            }
            a.setStaff(staff);
        }
        return ResponseEntity.ok(appointmentRepository.save(a));
    }

    public record RescheduleRequest(String newDate, String newTime, String note) {
    }

    /**
     * Manager moves an appointment to another date/time (e.g. staff can't attend)
     * and returns a ready-made customer message describing the change.
     */
    @PutMapping("/bookings/{appointmentId}/reschedule")
    public ResponseEntity<?> rescheduleBooking(@PathVariable Long appointmentId, @RequestBody RescheduleRequest req) {
        Appointment a = appointmentRepository.findById(appointmentId).orElse(null);
        if (a == null) return ResponseEntity.badRequest().body(Map.of("error", "Appointment not found"));
        LocalDate newDate = LocalDate.parse(req.newDate());
        LocalTime newTime = LocalTime.parse(req.newTime().contains(":") ? req.newTime() : req.newTime() + ":00");

        // appointments already in the past cannot be rescheduled at all
        if (a.getAppointmentDate().isBefore(LocalDate.now())) {
            return ResponseEntity.badRequest().body(Map.of("error",
                    "This appointment (" + a.getAppointmentDate() + ") is in the past and can no longer be rescheduled."));
        }
        // cannot move an appointment into the past
        if (newDate.isBefore(LocalDate.now())) {
            return ResponseEntity.badRequest().body(Map.of("error",
                    "Cannot reschedule to a past date (" + newDate + "). Pick today or a future date."));
        }

        // double-booking guard on the new slot
        boolean taken = appointmentRepository
                .existsByServiceServiceIdAndAppointmentDateAndStartTimeAndStatusNot(
                        a.getService().getServiceId(), newDate, newTime, "CANCELLED");
        if (taken && !(a.getAppointmentDate().equals(newDate) && a.getStartTime().equals(newTime))) {
            return ResponseEntity.status(409).body(Map.of("error", "That new slot is already booked. Pick another time."));
        }

        a.reschedule(newDate, newTime);
        Appointment saved = appointmentRepository.save(a);
        String note = req.note() == null ? "" : req.note();
        // display time in 12-hour format (matches the rest of the UI)
        String newTime12 = newTime.format(java.time.format.DateTimeFormatter
                .ofPattern("h:mm a", java.util.Locale.ENGLISH));
        return ResponseEntity.ok(Map.of(
                "appointmentId", saved.getAppointmentId(),
                "newDate", newDate.toString(),
                "newTime", newTime.toString(),
                "customerMessage", String.format(
                        "Your appointment #%d (%s) has been moved to %s at %s. %s",
                        saved.getAppointmentId(), saved.getService().getServiceName(), newDate, newTime12, note)));
    }

    /** Create a staff member with a login account — manager action. */
    public record NewStaffRequest(String staffName, String role, String email, String password) {
    }

    @PostMapping("/staff")
    public ResponseEntity<?> addStaffAccount(@RequestBody NewStaffRequest req) {
        List<Business> mine = businessRepository.findAll().stream()
                .filter(b -> b.getOwner() != null)
                .toList();
        if (mine.isEmpty()) return ResponseEntity.badRequest().body(Map.of("error", "No business found"));
        Business business = mine.get(0);

        com.hackathon.bookingsystem.entity.Staff staff =
                new com.hackathon.bookingsystem.entity.Staff(req.staffName(), req.role());
        staff.setBusiness(business);
        staffRepository.save(staff);

        if (userRepository.existsByEmailIgnoreCase(req.email())) {
            return ResponseEntity.badRequest().body(Map.of("error", "Email already used"));
        }
        var account = new com.hackathon.bookingsystem.entity.StaffAccount(
                req.staffName(), req.email(), req.password(), staff);
        userRepository.save(account);
        return ResponseEntity.ok(Map.of(
                "staffId", staff.getStaffId(),
                "name", staff.getStaffName(),
                "role", staff.getRole(),
                "loginEmail", req.email()));
    }

    // ---------- AI marketing suggestions ----------

    /**
     * AI marketing agent: generates a promotion suggestion for this business
     * based on the owner's instruction (e.g. "slow weekdays"). Uses the LLM
     * and returns suggested title/content + recommended publish timing.
     */
    @PostMapping("/marketing-suggest/{businessId}")
    public ResponseEntity<?> suggestPromotion(@PathVariable Long businessId,
                                              @RequestBody Map<String, String> body) {
        Business business = businessRepository.findById(businessId).orElse(null);
        if (business == null) return ResponseEntity.badRequest().body(Map.of("error", "Business not found"));

        List<Appointment> bookings = appointmentRepository.findByServiceBusinessBusinessId(businessId);
        String instruction = body.getOrDefault("instruction", "attract more customers this week");

        // Build a compact booking-history summary for the LLM
        StringBuilder history = new StringBuilder();
        bookings.forEach(a -> history.append(String.format("%s on %s %s (%s). ",
                a.getService() != null ? a.getService().getServiceName() : "?",
                a.getAppointmentDate(), a.getStartTime(), a.getStatus())));

        String prompt = """
                You are a marketing assistant for "%s" (%s), an appointment-based business.
                Existing services: %s
                Recent booking history: %s
                Owner instruction: "%s"

                Respond with ONLY a JSON object:
                {"title": "...", "content": "short promo message with a discount if appropriate", "applicableDay": "e.g. Monday (or Any day)", "applicableTime": "e.g. 8:00-10:00 (or Any time)", "recommendedTime": "e.g. publish Friday 7-9pm", "reason": "why this timing/content"}
                """
                .formatted(business.getBusinessName(), business.getBusinessCategory(),
                        serviceRepository.findByBusinessBusinessId(businessId).stream()
                                .map(Service::getServiceName).reduce((a, b2) -> a + ", " + b2).orElse("none"),
                        history.isEmpty() ? "no bookings yet" : history,
                        instruction.replace("\"", "'"));

        try {
            String llmJson = callLlmForPromotion(prompt);
            return ResponseEntity.ok(llmJson);
        } catch (Exception e) {
            return ResponseEntity.status(502).body(Map.of("error", "AI unavailable: " + e.getMessage()));
        }
    }

    /** Owner approves a suggestion -> saves it as a Promotion. */
    public record PromotionRequest(String title, String description, double discountValue,
                                   java.time.LocalDate startDate, java.time.LocalDate expiryDate,
                                   String voucherCode, String publishAs) {
    }

    @PostMapping("/promotions")
    public ResponseEntity<?> createPromotion(@RequestBody PromotionRequest req) {
        var promo = new com.hackathon.bookingsystem.entity.Promotion();
        promo.setTitle(req.title());
        promo.setDescription(req.description());
        promo.setDiscountValue(req.discountValue());
        promo.setStartDate(req.startDate());
        promo.setExpiryDate(req.expiryDate());
        promo.setStatus("ACTIVE");
        return ResponseEntity.ok(promotionRepository.save(promo));
    }

    @GetMapping("/promotions")
    public List<com.hackathon.bookingsystem.entity.Promotion> listPromotions(@RequestParam(required = false) Long ownerId) {
        // owners only see promotions for THEIR business (BR06)
        if (ownerId != null) {
            Business mine = businessRepository.findAll().stream()
                    .filter(b -> b.getOwner() != null && b.getOwner().getUserId().equals(ownerId))
                    .findFirst().orElse(null);
            if (mine == null) return List.of();
            return promotionRepository.findAll().stream()
                    .filter(p -> p.getBusiness() != null && p.getBusiness().getBusinessId().equals(mine.getBusinessId()))
                    .toList();
        }
        return promotionRepository.findAll();
    }

    // ---------- incoming bookings ----------

    @GetMapping("/bookings/{businessId}")
    public List<Appointment> businessBookings(@PathVariable Long businessId) {
        List<Appointment> list = appointmentRepository.findByServiceBusinessBusinessId(businessId);
        // upcoming first (by date+time), completed/no-show/cancelled last
        Map<String, Integer> rank = Map.of("BOOKED", 0, "RESCHEDULED", 1, "COMPLETED", 2, "NO_SHOW", 3, "CANCELLED", 4);
        list.sort((x, y) -> {
            int rx = rank.getOrDefault(x.getStatus(), 5), ry = rank.getOrDefault(y.getStatus(), 5);
            if (rx != ry) return rx - ry;
            return (x.getAppointmentDate() + "T" + x.getStartTime()).compareTo(y.getAppointmentDate() + "T" + y.getStartTime());
        });
        return list;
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
        // Completion is only valid once the slot's end time has passed —
        // you cannot complete an appointment that hasn't happened yet.
        if (status.equals("COMPLETED")) {
            LocalDateTime slotEnd = LocalDateTime.of(a.getAppointmentDate(),
                    a.getEndTime() != null ? a.getEndTime() : a.getStartTime());
            if (slotEnd.isAfter(LocalDateTime.now())) {
                // THROW a custom exception (caught by GlobalExceptionHandler)
                throw new SlotNotFinishedException("This appointment hasn't finished yet (slot ends " + slotEnd.toLocalDate() + " " + slotEnd.toLocalTime() + "). It can be marked completed only after that time.");
            }
        }
        a.setStatus(status);
        return ResponseEntity.ok(appointmentRepository.save(a));
    }
    private String callLlmForPromotion(String prompt) {
        try {
            String body = json.writeValueAsString(java.util.Map.of(
                    "model", model,
                    "messages", java.util.List.of(java.util.Map.of("role", "user", "content", prompt)),
                    "temperature", 0.7));
            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(baseUrl + "/chat/completions"))
                    .header("Authorization", "Bearer " + apiKey)
                    .header("Content-Type", "application/json")
                    .timeout(Duration.ofSeconds(45))
                    .POST(HttpRequest.BodyPublishers.ofString(body))
                    .build();
            HttpResponse<String> response = http.send(request, HttpResponse.BodyHandlers.ofString());
            JsonNode root = json.readTree(response.body());
            String content = root.path("choices").path(0).path("message").path("content").asText();
            int start = content.indexOf('{');
            int end = content.lastIndexOf('}');
            return (start >= 0 && end > start) ? content.substring(start, end + 1) : content;
        } catch (Exception e) {
            throw new RuntimeException(e.getMessage(), e);
        }
    }
}