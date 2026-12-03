package com.hackathon.bookingsystem.controller;

import com.hackathon.bookingsystem.entity.*;
import com.hackathon.bookingsystem.repository.*;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.*;
import java.util.stream.Collectors;

/**
 * Customer-side feature endpoints: reminders, discover feed with search
 * filters, vouchers (claim/redeem), reviews, notification preferences.
 */
@RestController
public class CustomerFeaturesController {

    private final UserRepository userRepository;
    private final BusinessRepository businessRepository;
    private final AppointmentRepository appointmentRepository;
    private final PromotionRepository promotionRepository;
    private final VoucherRepository voucherRepository;
    private final FavoriteRepository favoriteRepository;
    private final ServiceRepository serviceRepository;
    private final NotificationRepository notificationRepository;

    public CustomerFeaturesController(UserRepository userRepository,
                                      BusinessRepository businessRepository,
                                      AppointmentRepository appointmentRepository,
                                      PromotionRepository promotionRepository,
                                      VoucherRepository voucherRepository,
                                      FavoriteRepository favoriteRepository,
                              ServiceRepository serviceRepository,
                              NotificationRepository notificationRepository) {
        this.userRepository = userRepository;
        this.businessRepository = businessRepository;
        this.appointmentRepository = appointmentRepository;
        this.promotionRepository = promotionRepository;
        this.voucherRepository = voucherRepository;
        this.favoriteRepository = favoriteRepository;
        this.serviceRepository = serviceRepository;
        this.notificationRepository = notificationRepository;
    }

    private Customer customer(Long id) {
        User u = userRepository.findById(id).orElseThrow();
        if (!(u instanceof Customer c)) throw new IllegalArgumentException("Not a customer");
        return c;
    }

    // ================= REMINDERS =================

    /** Upcoming appointments within the next 7 days for reminders. */
    @GetMapping("/api/customer/reminders/{customerId}")
    public List<Appointment> reminders(@PathVariable Long customerId) {
        LocalDate now = LocalDate.now();
        LocalDate limit = now.plusDays(7);
        return appointmentRepository.findByCustomerUserId(customerId).stream()
                .filter(a -> "BOOKED".equals(a.getStatus()))
                .filter(a -> !a.getAppointmentDate().isBefore(now) && !a.getAppointmentDate().isAfter(limit))
                .sorted(Comparator.comparing(Appointment::getAppointmentDate))
                .toList();
    }

    // ================= DISCOVER / HOME FEED =================

    /** Promotions from businesses this customer has booked with (or favourited). */
    @GetMapping("/api/customer/feed/{customerId}")
    public List<Map<String, Object>> feed(@PathVariable Long customerId) {
        // businesses the customer has appointments with
        Set<Long> visited = appointmentRepository.findByCustomerUserId(customerId).stream()
                .filter(a -> a.getService() != null && a.getService().getBusiness() != null)
                .map(a -> a.getService().getBusiness().getBusinessId())
                .collect(Collectors.toSet());
        favoriteRepository.findByCustomerUserId(customerId)
                .forEach(f -> visited.add(f.getBusiness().getBusinessId()));

        LocalDate today = LocalDate.now();
        return promotionRepository.findAll().stream()
                .filter(p -> "ACTIVE".equals(p.getStatus()))
                .filter(p -> p.getBusiness() != null && visited.contains(p.getBusiness().getBusinessId()))
                .filter(p -> p.getExpiryDate() == null || !p.getExpiryDate().isBefore(today))
                .map(p -> Map.<String, Object>of(
                        "title", p.getTitle(),
                        "description", p.getDescription() == null ? "" : p.getDescription(),
                        "businessName", p.getBusiness().getBusinessName(),
                        "businessId", p.getBusiness().getBusinessId()))
                .toList();
    }

    /** Search businesses with filters: name/location text, budget (min price), category. */
    @GetMapping("/api/customer/search")
    public List<Map<String, Object>> search(@RequestParam(required = false) String q,
                                            @RequestParam(required = false) String category,
                                            @RequestParam(required = false) Double maxPrice) {
        return businessRepository.findAll().stream()
                .filter(b -> {
                    if (q != null && !q.isBlank()) {
                        String qq = q.toLowerCase();
                        boolean match = (b.getBusinessName() != null && b.getBusinessName().toLowerCase().contains(qq))
                                || (b.getAddress() != null && b.getAddress().toLowerCase().contains(qq))
                                || (b.getDescription() != null && b.getDescription().toLowerCase().contains(qq));
                        if (!match) return false;
                    }
                    if (category != null && !category.isBlank() && !category.equalsIgnoreCase("ALL")
                            && (b.getBusinessCategory() == null || !b.getBusinessCategory().equalsIgnoreCase(category))) return false;
                    if (maxPrice != null) {
                        Double min = serviceRepository.findByBusinessBusinessId(b.getBusinessId()).stream()
                                .filter(sv -> "ACTIVE".equals(sv.getStatus()))
                                .mapToDouble(Service::getPrice).min().orElse(Double.MAX_VALUE);
                        if (min > maxPrice) return false;
                    }
                    return true;
                })
                .map(b -> Map.<String, Object>of(
                        "businessId", b.getBusinessId(),
                        "businessName", b.getBusinessName(),
                        "category", b.getBusinessCategory() == null ? "" : b.getBusinessCategory(),
                        "description", b.getDescription() == null ? "" : b.getDescription(),
                        "address", b.getAddress() == null ? "" : b.getAddress(),
                        "imageUrl", b.getImageUrl() == null ? "" : b.getImageUrl(),
                        "operatingHours", b.getOperatingHours() == null ? "" : b.getOperatingHours(),
                        "aboutUs", b.getAboutUs() == null ? "" : b.getAboutUs(),
                        "minPrice", serviceRepository.findByBusinessBusinessId(b.getBusinessId()).stream()
                                .filter(sv -> "ACTIVE".equals(sv.getStatus()))
                                .mapToDouble(Service::getPrice).min().orElse(0)))
                .toList();
    }

    // ================= VOUCHERS =================

    /** Claim a public promotion as a voucher. */
    @PostMapping("/api/customer/vouchers/claim")
    public ResponseEntity<?> claimVoucher(@RequestBody Map<String, Object> body) {
        Long customerId = Long.valueOf(body.get("customerId").toString());
        Long promotionId = Long.valueOf(body.get("promotionId").toString());
        Promotion p = promotionRepository.findById(promotionId).orElse(null);
        if (p == null || !"ACTIVE".equals(p.getStatus())) {
            return ResponseEntity.badRequest().body(Map.of("error", "Promotion not available"));
        }
        Voucher v = new Voucher();
        v.setCustomer(customer(customerId));
        v.setBusiness(p.getBusiness());
        v.setTitle(p.getTitle());
        v.setDescription(p.getDescription());
        v.setDiscountValue(p.getDiscountValue() > 0 ? p.getDiscountValue() : 10.0);
        v.setExpiryDate(p.getExpiryDate());
        v.setCode("SGO-" + String.format("%05d", new Random().nextInt(100000)));
        v.setStatus("CLAIMED");
        voucherRepository.save(v);
        return ResponseEntity.ok(v);
    }

    /** Customer voucher wallet: claimed vs redeemed history. */
    @GetMapping("/api/customer/vouchers/{customerId}")
    public Map<String, Object> myVouchers(@PathVariable Long customerId) {
        List<Voucher> all = voucherRepository.findByCustomerUserId(customerId);
        List<Voucher> active = all.stream().filter(v -> "CLAIMED".equals(v.getStatus())).toList();
        List<Voucher> redeemed = all.stream().filter(v -> "USED".equals(v.getStatus())).toList();
        return Map.of("active", active, "redeemed", redeemed);
    }

    /** Enter a voucher code (claim by code, e.g. WELCOME20). */
    @PostMapping("/api/customer/vouchers/by-code")
    public ResponseEntity<?> claimByCode(@RequestBody Map<String, Object> body) {
        Long customerId = Long.valueOf(body.get("customerId").toString());
        String code = body.get("code").toString().trim();
        Voucher existing = voucherRepository.findByCodeIgnoreCase(code).orElse(null);
        if (existing == null) return ResponseEntity.status(404).body(Map.of("error", "Voucher code not found"));
        if (!"CLAIMED".equals(existing.getStatus()) || existing.getCustomer() != null) {
            return ResponseEntity.badRequest().body(Map.of("error", "Code already used"));
        }
        // assign to this customer
        existing.setCustomer(customer(customerId));
        return ResponseEntity.ok(voucherRepository.save(existing));
    }

    /** Redeem a voucher during booking (called by booking flow with voucherId). */
    @PutMapping("/api/customer/vouchers/{voucherId}/redeem")
    public ResponseEntity<?> redeem(@PathVariable Long voucherId) {
        Voucher v = voucherRepository.findById(voucherId).orElse(null);
        if (v == null || !"CLAIMED".equals(v.getStatus())) {
            return ResponseEntity.badRequest().body(Map.of("error", "Voucher not redeemable"));
        }
        v.setStatus("USED");
        v.setRedeemedAt(LocalDate.now());
        voucherRepository.save(v);
        return ResponseEntity.ok(v);
    }

    // ================= REVIEWS =================

    public record ReviewRequest(Long appointmentId, int rating, String comment) {
    }

    /** Rate & review a completed appointment — stored in notification feed of the business. */
    @PostMapping("/api/customer/reviews")
    public ResponseEntity<?> submitReview(@RequestBody ReviewRequest req) {
        Appointment a = appointmentRepository.findById(req.appointmentId()).orElse(null);
        if (a == null) return ResponseEntity.badRequest().body(Map.of("error", "Appointment not found"));
        if (!"COMPLETED".equals(a.getStatus())) {
            return ResponseEntity.badRequest().body(Map.of("error", "Only completed appointments can be reviewed"));
        }
        if (a.getService() != null && a.getService().getBusiness() != null) {
            Business biz = a.getService().getBusiness();
            // review surfaces as a notification in the owner's feed (Review class mapping)
            notificationRepository.save(new Notification(biz, "REVIEW",
                    "New " + req.rating() + "-star review from " + (a.getCustomer() != null ? a.getCustomer().getFullName() : "a customer"),
                    req.comment()));
        }
        return ResponseEntity.ok(Map.of("submitted", true, "rating", req.rating(), "comment", req.comment()));
    }

}
