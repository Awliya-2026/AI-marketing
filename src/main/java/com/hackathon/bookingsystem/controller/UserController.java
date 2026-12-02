package com.hackathon.bookingsystem.controller;

import com.hackathon.bookingsystem.entity.Business;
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

    public UserController(UserRepository userRepository, BusinessRepository businessRepository) {
        this.userRepository = userRepository;
        this.businessRepository = businessRepository;
    }

    public record RegisterRequest(String fullName, String email, String password, String role) {
    }

    // NOTE: plain-text "hash" for hackathon speed only — swap for BCrypt if time permits.
    @PostMapping("/register")
    public ResponseEntity<?> register(@RequestBody RegisterRequest req) {
        if (userRepository.existsByEmailIgnoreCase(req.email())) {
            return ResponseEntity.badRequest().body(Map.of("error", "Email already registered"));
        }
        var user = "OWNER".equalsIgnoreCase(req.role())
                ? new BusinessOwner(req.fullName(), req.email(), req.password())
                : new Customer(req.fullName(), req.email(), req.password());
        return ResponseEntity.ok(userRepository.save(user));
    }

    @PostMapping("/login")
    public ResponseEntity<?> login(@RequestBody Map<String, String> body) {
        return userRepository.findByEmailIgnoreCase(body.get("email"))
                .filter(u -> u.login(body.get("email"), body.get("password")))
                .<ResponseEntity<?>>map(u -> ResponseEntity.ok(Map.of(
                        "userId", u.getUserId(),
                        "role", u.getClass().getSimpleName(),
                        "dashboard", u.getDashboardSummary()))) // polymorphic method call
                .orElseGet(() -> ResponseEntity.status(401).body(Map.of("error", "Invalid email or password")));
    }

    @GetMapping("/businesses")
    public List<Business> listBusinesses() {
        return businessRepository.findAll();
    }
}
