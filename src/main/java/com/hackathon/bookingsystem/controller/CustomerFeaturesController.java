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
    private final FavouriteRepository favouriteRepository;
    private final ServiceRepository serviceRepository;
    private final NotificationRepository notificationRepository;

    public CustomerFeaturesController(UserRepository userRepository,
                                      BusinessRepository businessRepository,
                                      AppointmentRepository appointmentRepository,
                                      PromotionRepository promotionRepository,
                                      VoucherRepository voucherRepository,
                                      FavouriteRepository favouriteRepository,
                              ServiceRepository serviceRepository,
                              NotificationRepository notificationRepository) {
        this.userRepository = userRepository;
        this.businessRepository = businessRepository;
        this.appointmentRepository = appointmentRepository;
        this.promotionRepository = promotionRepository;
        this.voucherRepository = voucherRepository;
        this.favouriteRepository = favouriteRepository;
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
        favouriteRepository.findByCustomerUserId(customerId)
                .forEach(f -> visited.add(f.getBusiness().getBusinessId()));

        LocalDate today = LocalDate.now();
        // promotions this customer already claimed (voucher still active) are excluded from the feed
        Set<String> claimedKeys = new HashSet<>();
        voucherRepository.findByCustomerUserId(customerId).stream()
                .filter(v -> !"USED".equals(v.getStatus()) && !"EXPIRED".equals(v.getStatus()))
                .forEach(v -> claimedKeys.add(v.getTitle() + "::" + (v.getBusiness() != null ? v.getBusiness().getBusinessId() : 0)));
        return promotionRepository.findAll().stream()
                .filter(p -> "ACTIVE".equals(p.getStatus()))
                .filter(p -> !claimedKeys.contains(p.getTitle() + "::" + (p.getBusiness() != null ? p.getBusiness().getBusinessId() : 0)))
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
                        "businessCategory", b.getBusinessCategory() == null ? "" : b.getBusinessCategory(),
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
        // if the owner published this promotion AS a voucher, there is a POOL voucher
        // waiting: claim that instance (assigns it to this customer) instead of minting a copy
        Voucher pool = voucherRepository.findAll().stream()
                .filter(x -> "POOL".equals(x.getStatus()))
                .filter(x -> x.getBusiness() != null && p.getBusiness() != null
                        && x.getBusiness().getBusinessId().equals(p.getBusiness().getBusinessId()))
                .filter(x -> x.getTitle() != null && x.getTitle().equals(p.getTitle()))
                .findFirst().orElse(null);
        if (pool != null) {
            pool.setCustomer(customer(customerId));
            pool.setStatus("CLAIMED");
            voucherRepository.save(pool);
            return ResponseEntity.ok(pool);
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
    public ResponseEntity<?> redeem(@PathVariable Long voucherId,
                                    @RequestParam(required = false) Long businessId,
                                    @RequestParam(required = false) String date) {
        Voucher v = voucherRepository.findById(voucherId).orElse(null);
        if (v == null || !"CLAIMED".equals(v.getStatus())) {
            return ResponseEntity.badRequest().body(Map.of("error", "Voucher not redeemable"));
        }
        // business-match: voucher usable only at its own business
        if (businessId != null && v.getBusiness() != null && !v.getBusiness().getBusinessId().equals(businessId)) {
            return ResponseEntity.badRequest().body(Map.of("error", "This voucher is for " + v.getBusiness().getBusinessName() + " only"));
        }
        if (date != null) {
            LocalDate bookingDate = LocalDate.parse(date);
            // expiry
            if (v.getExpiryDate() != null && bookingDate.isAfter(v.getExpiryDate())) {
                return ResponseEntity.badRequest().body(Map.of("error", "Voucher expired on " + v.getExpiryDate()));
            }
            // day rule: description mentioning a weekday restricts the voucher to that day
            String desc = (v.getTitle() + " " + v.getDescription()).toLowerCase();
            java.time.DayOfWeek dow = bookingDate.getDayOfWeek();
            String[] names = {"monday", "tuesday", "wednesday", "thursday", "friday", "saturday", "sunday"};
            for (int k = 0; k < names.length; k++) {
                if (desc.contains(names[k]) && dow != java.time.DayOfWeek.of(k + 1)) {
                    return ResponseEntity.badRequest().body(Map.of("error", "This voucher is only valid on " + names[k].substring(0, 1).toUpperCase() + names[k].substring(1) + "s"));
                }
            }
        }
        v.setStatus("USED");
        v.setRedeemedAt(LocalDate.now());
        voucherRepository.save(v);
        return ResponseEntity.ok(v);
    }

    /**
     * Apply a promotion CODE (e.g. HELLOSMILE) at booking time.
     * Finds the active promotion advertising that code, claims its voucher for this
     * customer (or reuses an existing active one) and returns the voucher id so the
     * booking flow can redeem it. Same rules as claiming: ACTIVE + not expired.
     */
    @PostMapping("/api/customer/vouchers/apply-code")
    public ResponseEntity<?> applyCode(@RequestBody Map<String, Object> body) {
        Long customerId = Long.valueOf(body.get("customerId").toString());
        Long businessId = body.get("businessId") == null ? null : Long.valueOf(body.get("businessId").toString());
        String code = body.get("code").toString().trim();
        if (code.isEmpty()) return ResponseEntity.badRequest().body(Map.of("error", "Type a code first"));

        // the promotion advertises its code in the description: "... | Code: XXX | ..."
        Promotion promo = promotionRepository.findByDescriptionContainingIgnoreCase(code).stream()
                .filter(p -> "ACTIVE".equals(p.getStatus()))
                .filter(p -> p.getDescription() != null && p.getDescription().toUpperCase().contains("CODE: " + code.toUpperCase()))
                .findFirst().orElse(null);
        if (promo == null) return ResponseEntity.status(404).body(Map.of("error", "Promotion code not found: " + code));
        if (promo.getExpiryDate() != null && promo.getExpiryDate().isBefore(LocalDate.now())) {
            return ResponseEntity.badRequest().body(Map.of("error", "This promotion expired on " + promo.getExpiryDate()));
        }
        if (businessId != null && promo.getBusiness() != null && !promo.getBusiness().getBusinessId().equals(businessId)) {
            return ResponseEntity.badRequest().body(Map.of("error",
                    "This code is for " + promo.getBusiness().getBusinessName() + " only"));
        }

        // reuse an active voucher from a previous claim of this promotion, else claim a new one
        Voucher v = voucherRepository.findByCustomerUserId(customerId).stream()
                .filter(x -> "CLAIMED".equals(x.getStatus()))
                .filter(x -> x.getTitle() != null && x.getTitle().equals(promo.getTitle()))
                .filter(x -> x.getBusiness() != null && promo.getBusiness() != null
                        && x.getBusiness().getBusinessId().equals(promo.getBusiness().getBusinessId()))
                .findFirst().orElse(null);
        if (v == null) {
            v = new Voucher();
            v.setCustomer(customer(customerId));
            v.setBusiness(promo.getBusiness());
            v.setTitle(promo.getTitle());
            v.setDescription(promo.getDescription());
            v.setDiscountValue(promo.getDiscountValue() > 0 ? promo.getDiscountValue() : 10.0);
            v.setExpiryDate(promo.getExpiryDate());
            v.setCode("SGO-" + String.format("%05d", new Random().nextInt(100000)));
            v.setStatus("CLAIMED");
            voucherRepository.save(v);
        }
        return ResponseEntity.ok(Map.of(
                "voucherId", v.getVoucherId(),
                "code", v.getCode(),
                "title", v.getTitle() == null ? "" : v.getTitle(),
                "discountValue", v.getDiscountValue()));
    }

    /** Voucher validity check before booking (business match + day rule + expiry). */
    @GetMapping("/api/customer/vouchers/validate")
    public Map<String, Object> validateVoucher(@RequestParam Long voucherId,
                                               @RequestParam Long businessId,
                                               @RequestParam String date) {
        Voucher v = voucherRepository.findById(voucherId).orElse(null);
        if (v == null) return Map.of("ok", false, "reason", "Voucher not found");
        if (!"CLAIMED".equals(v.getStatus())) return Map.of("ok", false, "reason", "Voucher already used or expired");
        if (v.getBusiness() != null && !v.getBusiness().getBusinessId().equals(businessId)) {
            return Map.of("ok", false, "reason", "This voucher is for " + v.getBusiness().getBusinessName() + " only");
        }
        if (v.getExpiryDate() != null && LocalDate.parse(date).isAfter(v.getExpiryDate())) {
            return Map.of("ok", false, "reason", "Voucher expired on " + v.getExpiryDate());
        }
        String desc = (v.getTitle() + " " + v.getDescription()).toLowerCase();
        java.time.DayOfWeek dow = LocalDate.parse(date).getDayOfWeek();
        String[] names = {"monday", "tuesday", "wednesday", "thursday", "friday", "saturday", "sunday"};
        for (int k = 0; k < names.length; k++) {
            if (desc.contains(names[k]) && dow != java.time.DayOfWeek.of(k + 1)) {
                return Map.of("ok", false, "reason", "This voucher is only valid on " + names[k].substring(0, 1).toUpperCase() + names[k].substring(1) + "s");
            }
        }
        return Map.of("ok", true);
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
            Map<String, Object> review = new HashMap<>();
            review.put("customer", a.getCustomer() != null ? a.getCustomer().getFullName() : "A customer");
            review.put("rating", req.rating());
            review.put("comment", req.comment());
            review.put("date", LocalDate.now().toString());
            review.put("appointmentId", a.getAppointmentId());
            ReviewController.addReview(biz.getBusinessId(), review);
            // review also surfaces as a notification in the owner's feed
            notificationRepository.save(new Notification(biz, "REVIEW",
                    "New " + req.rating() + "-star review from " + (a.getCustomer() != null ? a.getCustomer().getFullName() : "a customer"),
                    req.comment()));
        }
        return ResponseEntity.ok(Map.of("submitted", true, "rating", req.rating(), "comment", req.comment()));
    }

}
