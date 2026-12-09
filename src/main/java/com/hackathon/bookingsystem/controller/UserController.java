package com.hackathon.bookingsystem.controller;

import com.hackathon.bookingsystem.entity.Business;
import com.hackathon.bookingsystem.entity.User;
import com.hackathon.bookingsystem.entity.BusinessOwner;
import com.hackathon.bookingsystem.entity.Customer;
import com.hackathon.bookingsystem.repository.BusinessRepository;
import com.hackathon.bookingsystem.repository.UserRepository;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/users")
public class UserController {

    private final UserRepository userRepository;
    private final BusinessRepository businessRepository;
    private final com.hackathon.bookingsystem.repository.StaffRepository staffRepository;
    private final com.hackathon.bookingsystem.repository.NotificationRepository notificationRepository;

    public UserController(UserRepository userRepository, BusinessRepository businessRepository,
                          com.hackathon.bookingsystem.repository.StaffRepository staffRepository,
                          com.hackathon.bookingsystem.repository.NotificationRepository notificationRepository) {
        this.userRepository = userRepository;
        this.businessRepository = businessRepository;
        this.staffRepository = staffRepository;
        this.notificationRepository = notificationRepository;
    }

    public record RegisterRequest(String fullName, String email, String password, String role,
                                  Long businessId, String staffRole) {
    }

    // NOTE: plain-text "hash" for hackathon speed only — swap for BCrypt if time permits.
    @PostMapping("/register")
    public ResponseEntity<?> register(@RequestBody RegisterRequest req) {
        if (userRepository.existsByEmailIgnoreCase(req.email())) {
            return ResponseEntity.badRequest().body(Map.of("error", "Email already registered"));
        }
        // STAFF self-registration: account is PENDING until the business owner approves it
        if ("STAFF".equalsIgnoreCase(req.role())) {
            if (req.businessId() == null || req.staffRole() == null || req.staffRole().isBlank()) {
                return ResponseEntity.badRequest().body(Map.of("error", "Staff registration needs a business and a position"));
            }
            Business biz = businessRepository.findById(req.businessId()).orElse(null);
            if (biz == null) return ResponseEntity.badRequest().body(Map.of("error", "Business not found"));

            com.hackathon.bookingsystem.entity.Staff staff =
                    new com.hackathon.bookingsystem.entity.Staff(req.fullName(), req.staffRole());
            staff.setBusiness(biz);
            staff.setStatus("PENDING");
            staffRepository.save(staff);

            com.hackathon.bookingsystem.entity.StaffAccount account =
                    new com.hackathon.bookingsystem.entity.StaffAccount(req.fullName(), req.email(), req.password(), staff);
            account.setAccountStatus("PENDING");
            userRepository.save(account);

            // notify the owner for approval
            notificationRepository.save(new com.hackathon.bookingsystem.entity.Notification(biz, "SYSTEM",
                    "Staff approval needed: " + req.fullName(),
                    req.fullName() + " requested to join as " + req.staffRole()
                            + ". Approve to activate their login (staffId " + staff.getStaffId() + ")."));
            return ResponseEntity.ok(Map.of("pending", true,
                    "message", "Registration submitted — pending approval from " + biz.getBusinessName() + "."));
        }
        var user = "OWNER".equalsIgnoreCase(req.role())
                ? new BusinessOwner(req.fullName(), req.email(), req.password())
                : new Customer(req.fullName(), req.email(), req.password());
        return ResponseEntity.ok(userRepository.save(user));
    }

    @PostMapping("/login")
    public ResponseEntity<?> login(@RequestBody Map<String, String> body) {
        String email = body.get("email");
        String password = body.get("password");
        var found = userRepository.findByEmailIgnoreCase(email);
        if (found.isEmpty()) {
            return ResponseEntity.status(401).body(Map.of("error", "The email entered has not been registered"));
        }
        User u = found.get();
        if (!u.login(email, password)) {
            return ResponseEntity.status(401).body(Map.of("error", "Incorrect password"));
        }
        // pending staff accounts cannot log in until the owner approves them
        if ("PENDING".equals(u.getAccountStatus())) {
            return ResponseEntity.status(403).body(Map.of(
                    "error", "Your staff account is still pending approval from the business owner. Please wait for their approval.",
                    "pending", true));
        }
        return ResponseEntity.ok(Map.of(
                "userId", u.getUserId(),
                "role", u.getClass().getSimpleName(),
                "fullName", u.getFullName(),
                "dashboard", u.getDashboardSummary())); // polymorphic method call
    }

    /** Account profile view (no password/card details returned). */
    @GetMapping("/{userId}")
    public ResponseEntity<?> getProfile(@PathVariable Long userId) {
        return userRepository.findById(userId)
                .<ResponseEntity<?>>map(u -> ResponseEntity.ok(Map.of(
                        "userId", u.getUserId(),
                        "fullName", u.getFullName(),
                        "email", u.getEmail(),
                        "phoneNumber", u.getPhoneNumber() == null ? "" : u.getPhoneNumber(),
                        "gender", u.getGender() == null ? "" : u.getGender(),
                        "age", u.getAge() == null ? "" : u.getAge(),
                        "hasCard", u.getCardNumber() != null && !u.getCardNumber().isBlank(),
                        "marketingPreference", u instanceof Customer c ? c.isMarketingPreference() : false,
                        "role", u.getClass().getSimpleName())))
                .orElseGet(() -> ResponseEntity.notFound().build());
    }

    /** Profile update: name, phone, gender, age, card (optional payment detail). */
    public record ProfileRequest(String fullName, String phoneNumber, String gender,
                                 Integer age, String cardNumber, Boolean marketingPreference) {
    }

    @PutMapping("/{userId}")
    public ResponseEntity<?> updateProfile(@PathVariable Long userId, @RequestBody ProfileRequest req) {
        return userRepository.findById(userId)
                .<ResponseEntity<?>>map(u -> {
                    if (req.fullName() != null && !req.fullName().isBlank()) u.setFullName(req.fullName());
                    if (req.phoneNumber() != null) u.setPhoneNumber(req.phoneNumber());
                    if (req.gender() != null && !req.gender().isBlank()) u.setGender(req.gender());
                    if (req.age() != null) u.setAge(req.age());
                    if (req.cardNumber() != null && !req.cardNumber().isBlank()) u.setCardNumber(req.cardNumber());
                    if (req.marketingPreference() != null && u instanceof Customer c) c.setMarketingPreference(req.marketingPreference());
                    userRepository.save(u);
                    return ResponseEntity.ok(Map.of("updated", true));
                })
                .orElseGet(() -> ResponseEntity.notFound().build());
    }

    @GetMapping("/businesses")
    public List<Business> listBusinesses() {
        return businessRepository.findAll();
    }
}
