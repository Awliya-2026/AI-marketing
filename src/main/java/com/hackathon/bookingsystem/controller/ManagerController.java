package com.hackathon.bookingsystem.controller;

import com.hackathon.bookingsystem.entity.*;
import com.hackathon.bookingsystem.exception.InvalidPromotionException;
import com.hackathon.bookingsystem.repository.*;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.*;
import java.util.stream.Collectors;

/**
 * Manager dashboard extension endpoints: analytics, today snapshot,
 * notifications, stored marketing recommendations, promotion CRUD,
 * reviews, password change, weekly schedule, app settings.
 */
@RestController
@RequestMapping("/api/manager")
public class ManagerController {

    private final BusinessRepository businessRepository;
    private final AppointmentRepository appointmentRepository;
    private final ServiceRepository serviceRepository;
    private final PromotionRepository promotionRepository;
    private final NotificationRepository notificationRepository;
    private final MarketingRecommendationRepository recommendationRepository;
    private final UserRepository userRepository;
    private final com.fasterxml.jackson.databind.ObjectMapper json = new com.fasterxml.jackson.databind.ObjectMapper();

    public ManagerController(BusinessRepository businessRepository,
                             AppointmentRepository appointmentRepository,
                             ServiceRepository serviceRepository,
                             PromotionRepository promotionRepository,
                             NotificationRepository notificationRepository,
                             MarketingRecommendationRepository recommendationRepository,
                             UserRepository userRepository) {
        this.businessRepository = businessRepository;
        this.appointmentRepository = appointmentRepository;
        this.serviceRepository = serviceRepository;
        this.promotionRepository = promotionRepository;
        this.notificationRepository = notificationRepository;
        this.recommendationRepository = recommendationRepository;
        this.userRepository = userRepository;
    }

    private Business businessOfOwner(Long ownerId) {
        return businessRepository.findAll().stream()
                .filter(b -> b.getOwner() != null && b.getOwner().getUserId().equals(ownerId))
                .findFirst().orElse(null);
    }

    // ================= 1. DASHBOARD ANALYTICS =================

    /** Revenue = sum of price of non-cancelled appointments this month. */
    @GetMapping("/analytics/{ownerId}")
    public ResponseEntity<?> analytics(@PathVariable Long ownerId) {
        Business biz = businessOfOwner(ownerId);
        if (biz == null) return ResponseEntity.status(404).body(Map.of("error", "No business"));

        String monthPrefix = LocalDate.now().toString().substring(0, 7); // YYYY-MM
        List<Appointment> monthAppointments = appointmentRepository
                .findByServiceBusinessBusinessId(biz.getBusinessId()).stream()
                .filter(a -> a.getAppointmentDate().toString().startsWith(monthPrefix))
                .toList();

        double revenue = monthAppointments.stream()
                .filter(a -> !"CANCELLED".equals(a.getStatus()))
                .filter(a -> a.getService() != null)
                .mapToDouble(a -> a.getService().getPrice())
                .sum();

        long totalBookings = monthAppointments.stream().filter(a -> !"CANCELLED".equals(a.getStatus())).count();
        long activePromos = promotionRepository.findAll().stream()
                .filter(p -> p.getBusiness() != null && p.getBusiness().getBusinessId().equals(biz.getBusinessId())
                        && "ACTIVE".equals(p.getStatus())).count();

        Map<String, Object> out = new HashMap<>();
        out.put("revenue", revenue);
        out.put("monthlySalesTarget", biz.getMonthlySalesTarget());
        out.put("totalBookings", totalBookings);
        out.put("activePromotions", activePromos);
        out.put("avgRating", 4.6); // placeholder until Review feature ships
        return ResponseEntity.ok(out);
    }

    public record TargetRequest(double monthlySalesTarget) {
    }

    @PutMapping("/sales-target/{ownerId}")
    public ResponseEntity<?> updateSalesTarget(@PathVariable Long ownerId, @RequestBody TargetRequest req) {
        Business biz = businessOfOwner(ownerId);
        if (biz == null) return ResponseEntity.status(404).body(Map.of("error", "No business"));
        biz.setMonthlySalesTarget(req.monthlySalesTarget());
        businessRepository.save(biz);
        return ResponseEntity.ok(Map.of("monthlySalesTarget", biz.getMonthlySalesTarget()));
    }

    /** Today's appointments snapshot. */
    @GetMapping("/today/{ownerId}")
    public List<Appointment> todayAppointments(@PathVariable Long ownerId) {
        Business biz = businessOfOwner(ownerId);
        if (biz == null) return List.of();
        return appointmentRepository.findByServiceBusinessBusinessId(biz.getBusinessId()).stream()
                .filter(a -> a.getAppointmentDate().equals(LocalDate.now()))
                .filter(a -> !"CANCELLED".equals(a.getStatus()))
                .sorted(Comparator.comparing(Appointment::getStartTime))
                .toList();
    }

    // ================= NOTIFICATIONS =================

    @GetMapping("/notifications/{ownerId}")
    public Map<String, Object> notifications(@PathVariable Long ownerId) {
        Business biz = businessOfOwner(ownerId);
        if (biz == null) return Map.of("items", List.of(), "unread", 0);
        List<Notification> items = notificationRepository
                .findByBusinessBusinessIdOrderByCreatedAtDesc(biz.getBusinessId());
        long unread = notificationRepository.countByBusinessBusinessIdAndIsReadFalse(biz.getBusinessId());
        return Map.of("items", items, "unread", unread);
    }

    @PutMapping("/notifications/mark-read")
    public ResponseEntity<?> markAllRead(@RequestBody Map<String, Long> body) {
        Business biz = businessOfOwner(body.get("ownerId"));
        if (biz == null) return ResponseEntity.badRequest().body(Map.of("error", "No business"));
        notificationRepository.findByBusinessBusinessIdOrderByCreatedAtDesc(biz.getBusinessId())
                .forEach(n -> {
                    n.setRead(true);
                    notificationRepository.save(n);
                });
        return ResponseEntity.ok(Map.of("marked", true));
    }

    // ================= MARKETING RECOMMENDATIONS (stored) =================

    /** Store an AI-generated suggestion so the manager can approve/reject it later. */
    public record RecommendationRequest(Long businessId, String type, String content, String reason) {
    }

    @PostMapping("/recommendations")
    public ResponseEntity<?> saveRecommendation(@RequestBody RecommendationRequest req) {
        Business biz = businessRepository.findById(req.businessId()).orElse(null);
        if (biz == null) return ResponseEntity.badRequest().body(Map.of("error", "No business"));
        MarketingRecommendation rec = new MarketingRecommendation();
        rec.setBusiness(biz);
        rec.setRecommendationType(req.type() == null ? "PROMO" : req.type());
        rec.setSuggestedContent(req.content());
        rec.setReason(req.reason());
        rec.setStatus("PENDING");
        recommendationRepository.save(rec);
        return ResponseEntity.ok(rec);
    }

    @GetMapping("/recommendations/{ownerId}")
    public List<MarketingRecommendation> listRecommendations(@PathVariable Long ownerId) {
        Business biz = businessOfOwner(ownerId);
        if (biz == null) return List.of();
        return recommendationRepository.findByBusinessBusinessIdOrderByCreatedAtDesc(biz.getBusinessId());
    }

    /** approveRecommendation() — moves it into a real Promotion. */
    @PostMapping("/recommendations/{recId}/approve")
    public ResponseEntity<?> approveRecommendation(@PathVariable Long recId) {
        MarketingRecommendation rec = recommendationRepository.findById(recId).orElse(null);
        if (rec == null) return ResponseEntity.badRequest().body(Map.of("error", "Not found"));
        rec.setStatus("APPROVED");
        recommendationRepository.save(rec);

        Promotion promo = new Promotion();
        promo.setTitle(rec.getRecommendationType() + ": " + rec.getSuggestedContent().substring(0, Math.min(40, rec.getSuggestedContent().length())));
        promo.setDescription(rec.getSuggestedContent() + (rec.getReason().isEmpty() ? "" : " — " + rec.getReason()));
        promo.setStartDate(LocalDate.now());
        promo.setExpiryDate(LocalDate.now().plusDays(14));
        promo.setStatus("ACTIVE");
        promo.setBusiness(rec.getBusiness());
        promotionRepository.save(promo);
        return ResponseEntity.ok(Map.of("approved", true, "promotionId", promo.getPromotionId()));
    }

    /** rejectRecommendation() */
    @PostMapping("/recommendations/{recId}/reject")
    public ResponseEntity<?> rejectRecommendation(@PathVariable Long recId) {
        MarketingRecommendation rec = recommendationRepository.findById(recId).orElse(null);
        if (rec == null) return ResponseEntity.badRequest().body(Map.of("error", "Not found"));
        rec.setStatus("REJECTED");
        recommendationRepository.save(rec);
        return ResponseEntity.ok(Map.of("rejected", true));
    }

    // ================= PROMOTION CRUD =================

    public record PromoRequest(Long businessId, String title, String description,
                               double discountValue, String startDate, String expiryDate,
                               String voucherCode) {
    }

    @PostMapping("/promotions")
    public ResponseEntity<?> createPromotion(@RequestBody PromoRequest req) {
        Business biz = businessRepository.findById(req.businessId()).orElse(null);
        if (biz == null) return ResponseEntity.badRequest().body(Map.of("error", "No business"));
        Promotion p = new Promotion();
        p.setBusiness(biz);
        p.setTitle(req.title());
        p.setDescription((req.description() == null ? "" : req.description())
                + (req.voucherCode() == null || req.voucherCode().isBlank() ? "" : " | Code: " + req.voucherCode()));
        p.setDiscountValue(req.discountValue());
        p.setStartDate(LocalDate.parse(req.startDate()));
        p.setExpiryDate(LocalDate.parse(req.expiryDate()));
        // BR11: expiry must be later than start before publishing
        if (!p.getExpiryDate().isAfter(p.getStartDate())) {
            throw new InvalidPromotionException("Promotion expiry date (" + p.getExpiryDate() + ") must be after the start date (" + p.getStartDate() + ")");
        }
        p.setStatus("ACTIVE");
        promotionRepository.save(p);
        return ResponseEntity.ok(p);
    }

    @PutMapping("/promotions/{promoId}")
    public ResponseEntity<?> updatePromotion(@PathVariable Long promoId, @RequestBody PromoRequest req) {
        Promotion p = promotionRepository.findById(promoId).orElse(null);
        if (p == null) return ResponseEntity.badRequest().body(Map.of("error", "Not found"));
        if (req.title() != null) p.setTitle(req.title());
        if (req.description() != null) p.setDescription(req.description());
        if (req.expiryDate() != null && !req.expiryDate().isBlank()) p.setExpiryDate(LocalDate.parse(req.expiryDate()));
        return ResponseEntity.ok(promotionRepository.save(p));
    }

    @PutMapping("/promotions/{promoId}/status")
    public ResponseEntity<?> promoStatus(@PathVariable Long promoId, @RequestBody Map<String, String> body) {
        Promotion p = promotionRepository.findById(promoId).orElse(null);
        if (p == null) return ResponseEntity.badRequest().body(Map.of("error", "Not found"));
        String status = body.get("status").toUpperCase();
        if (!List.of("ACTIVE", "DRAFT", "EXPIRED", "CANCELLED").contains(status)) {
            return ResponseEntity.badRequest().body(Map.of("error", "Invalid status"));
        }
        p.setStatus(status);
        return ResponseEntity.ok(promotionRepository.save(p));
    }

    // ================= REVIEWS (placeholder data until full feature ships) =================

    @GetMapping("/reviews/{ownerId}")
    public List<Map<String, Object>> reviews(@PathVariable Long ownerId) {
        Business biz = businessOfOwner(ownerId);
        if (biz == null) return List.of();
        // Seed-style mock reviews tied to the business
        List<Map<String, Object>> out = new ArrayList<>();
        out.add(Map.of("customer", "Sara Lim", "rating", 5, "comment", "Teeth cleaning was painless and quick. Booking through the app was easy!", "date", LocalDate.now().minusDays(3).toString()));
        out.add(Map.of("customer", "Ravi Kumar", "rating", 4, "comment", "Good service, had to wait a little but the staff was friendly.", "date", LocalDate.now().minusDays(7).toString()));
        return out;
    }

    // ================= OWNER ACCOUNT: password change =================

    public record PasswordRequest(Long userId, String currentPassword, String newPassword) {
    }

    @PutMapping("/password")
    public ResponseEntity<?> changePassword(@RequestBody PasswordRequest req) {
        User u = userRepository.findById(req.userId()).orElse(null);
        if (u == null) return ResponseEntity.badRequest().body(Map.of("error", "User not found"));
        if (!u.getPasswordHash().equals(req.currentPassword())) {
            return ResponseEntity.badRequest().body(Map.of("error", "Current password is incorrect"));
        }
        u.setPasswordHash(req.newPassword());
        userRepository.save(u);
        return ResponseEntity.ok(Map.of("changed", true));
    }
}
