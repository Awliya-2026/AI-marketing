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
import com.hackathon.bookingsystem.repository.StaffRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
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
                           StaffRepository staffRepository) {
        this.businessRepository = businessRepository;
        this.serviceRepository = serviceRepository;
        this.appointmentRepository = appointmentRepository;
        this.promotionRepository = promotionRepository;
        this.staffRepository = staffRepository;
    }

    // ---------- business profile ----------

    public record BusinessRequest(Long ownerId, String name, String description,
                                  String address, String contactNumber, String operatingHours,
                                  String aboutUs) {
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
        if (req.aboutUs() != null) b.setAboutUs(req.aboutUs());
        return ResponseEntity.ok(businessRepository.save(b));
    }

    /** Staff list for the dashboard filters. */
    @GetMapping("/staff/{businessId}")
    public List<com.hackathon.bookingsystem.entity.Staff> staff(@PathVariable Long businessId) {
        return staffRepository.findByBusinessBusinessId(businessId);
    }

    // ---------- services ----------

    public record ServiceRequest(Long businessId, String serviceName, String description,
                                 double price, String category, String imageUrl) {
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
        if (req.imageUrl() != null && !req.imageUrl().isBlank()) service.setImageUrl(req.imageUrl());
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
                {"title": "...", "content": "short promo message with a discount if appropriate", "recommendedTime": "e.g. Friday 7-9pm", "reason": "why this timing/content"}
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
                                   java.time.LocalDate startDate, java.time.LocalDate expiryDate) {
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
    public List<com.hackathon.bookingsystem.entity.Promotion> listPromotions() {
        return promotionRepository.findAll();
    }

    /** Public endpoint: customers browse active promotions (only ACTIVE ones, not expired). */
    @GetMapping("/public-promotions")
    public List<com.hackathon.bookingsystem.entity.Promotion> publicPromotions() {
        java.time.LocalDate today = java.time.LocalDate.now();
        return promotionRepository.findAll().stream()
                .filter(p -> "ACTIVE".equals(p.getStatus()))
                .filter(p -> p.getExpiryDate() == null || !p.getExpiryDate().isBefore(today))
                .toList();
    }

    private String callLlmForPromotion(String prompt) {
        try {
            String body = json.writeValueAsString(java.util.Map.of(
                    "model", model,
                    "messages", List.of(java.util.Map.of("role", "user", "content", prompt)),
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
