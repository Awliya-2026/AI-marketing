package com.hackathon.bookingsystem.config;

import com.hackathon.bookingsystem.entity.*;
import com.hackathon.bookingsystem.repository.*;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.boot.CommandLineRunner;
import org.springframework.core.annotation.Order;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.time.LocalTime;

/**
 * Seeds the database from mock-data-transformed.json (classpath resource).
 * Replaces the old hard-coded demo loader.
 */
@Component
@Order(1) // runs before TxtFileService (@Order(2)), which exports the seeded data to .txt
public class MockDataLoader implements CommandLineRunner {

    private final UserRepository userRepository;
    private final BusinessRepository businessRepository;
    private final ServiceRepository serviceRepository;
    private final AppointmentRepository appointmentRepository;
    private final StaffRepository staffRepository;
    private final PromotionRepository promotionRepository;
    private final StaffLeaveRepository staffLeaveRepository;
    private final NotificationRepository notificationRepository;
    private final com.hackathon.bookingsystem.repository.VoucherRepository voucherRepository;
    private final ObjectMapper json = new ObjectMapper();

    public MockDataLoader(UserRepository userRepository, BusinessRepository businessRepository,
                          ServiceRepository serviceRepository, AppointmentRepository appointmentRepository,
                          StaffRepository staffRepository, PromotionRepository promotionRepository,
                          StaffLeaveRepository staffLeaveRepository, NotificationRepository notificationRepository,
                          com.hackathon.bookingsystem.repository.VoucherRepository voucherRepository) {
        this.userRepository = userRepository;
        this.businessRepository = businessRepository;
        this.serviceRepository = serviceRepository;
        this.appointmentRepository = appointmentRepository;
        this.staffRepository = staffRepository;
        this.promotionRepository = promotionRepository;
        this.staffLeaveRepository = staffLeaveRepository;
        this.notificationRepository = notificationRepository;
        this.voucherRepository = voucherRepository;
    }

    @Override
    public void run(String... args) {
        if (userRepository.count() > 0) return; // seed only once
        try {
            JsonNode root = json.readTree(new ClassPathResource("mock-data-transformed.json").getInputStream());

            // ---------- customers ----------
            root.path("customers").forEach(c -> {
                Customer customer = new Customer(c.path("username").asText(), c.path("email").asText(), c.path("password").asText());
                if (!c.path("gender").isNull() && !c.path("gender").isMissingNode()) customer.setGender(c.path("gender").asText());
                userRepository.save(customer);
            });

            // ---------- businesses + managers + staff + services ----------
            root.path("businesses").forEach(bNode -> {
                String bizId = bNode.path("id").asText();
                Business biz = new Business(bNode.path("name").asText(), bNode.path("category").asText());
                biz.setDescription(bNode.path("description").asText());
                biz.setAddress(bNode.path("address").asText());
                biz.setContactNumber(bNode.path("phone").asText());
                biz.setOperatingHours(bNode.path("operatingHours").asText());
                if (bNode.has("monthlySalesTarget")) biz.setMonthlySalesTarget(bNode.path("monthlySalesTarget").asDouble());

                JsonNode mgr = bNode.path("manager");
                BusinessOwner owner = new BusinessOwner(mgr.path("username").asText(), mgr.path("email").asText(), mgr.path("password").asText());
                userRepository.save(owner);
                biz.setOwner(owner);
                businessRepository.save(biz);

                JsonNode staffArr = bNode.path("staff");
                staffArr.forEach(st -> {
                    Staff staff = new Staff(st.path("username").asText(), st.path("role").asText());
                    staff.setBusiness(biz);
                    staffRepository.save(staff);
                    userRepository.save(new StaffAccount(st.path("username").asText(), st.path("email").asText(), st.path("password").asText(), staff));
                });

                JsonNode svcArr = bNode.path("services");
                svcArr.forEach(sv -> {
                    // "category" in the JSON is the legacy name; it now maps to the cancellation policy
                    String policy = sv.path("policy").asText(sv.path("category").asText("LENIENT")).toUpperCase();
                    Service service;
                    double price = sv.path("price_myr").asDouble();
                    switch (policy) {
                        case "DENTAL", "STRICT": service = new StrictService(sv.path("name").asText(), sv.path("description").asText(), price); break;
                        case "HOTEL", "STRICTEST": service = new StrictestService(sv.path("name").asText(), sv.path("description").asText(), price); break;
                        default: service = new LenientService(sv.path("name").asText(), sv.path("description").asText(), price);
                    }
                    service.setPolicy(policy.equals("DENTAL") ? "STRICT" : policy.equals("HOTEL") ? "STRICTEST" : policy.equals("SALON") ? "LENIENT" : policy);
                    service.setBusiness(biz);
                    serviceRepository.save(service);
                });

                JsonNode promoArr = bNode.path("promotions");
                promoArr.forEach(p -> {
                    Promotion promo = new Promotion();
                    promo.setTitle(p.path("name").asText());
                    promo.setDescription(p.path("description").asText() + " | Code: " + p.path("voucher_code").asText()
                            + (p.path("conditions").asText().isEmpty() ? "" : " | Conditions: " + p.path("conditions").asText()));
                    promo.setDiscountValue(p.path("discount_value").asDouble());
                    promo.setStartDate(LocalDate.parse(p.path("valid_from").asText()));
                    promo.setExpiryDate(LocalDate.parse(p.path("valid_until").asText()));
                    promo.setStatus("ACTIVE");
                    promo.setBusiness(biz);
                    promotionRepository.save(promo);

                    // every promotion is also claimable: seed a POOL voucher instance
                    // (no customer yet — claiming assigns one) so the Vouchers page is populated
                    com.hackathon.bookingsystem.entity.Voucher pool = new com.hackathon.bookingsystem.entity.Voucher();
                    pool.setBusiness(biz);
                    pool.setTitle(promo.getTitle());
                    pool.setDescription(promo.getDescription());
                    pool.setDiscountValue(promo.getDiscountValue() > 0 ? promo.getDiscountValue() : 10.0);
                    pool.setExpiryDate(promo.getExpiryDate());
                    pool.setCode(p.path("voucher_code").asText());
                    pool.setStatus("POOL");
                    voucherRepository.save(pool);
                });
            });

            // ---------- bookings ----------
            root.path("bookings").forEach(bNode -> {
                try {
                    String cusEmail = bNode.path("customer_email").asText();
                    String svcId = bNode.path("service_id").asText();
                    // resolve entities by email/id using our generated ids (email unique; services saved in order)
                    User customer = userRepository.findAll().stream()
                            .filter(u -> u.getEmail().equalsIgnoreCase(cusEmail)).findFirst().orElse(null);
                    Service service = serviceRepository.findAll().stream()
                            .filter(sv -> sv.getServiceName().equals(bNode.path("service_name").asText())
                                    && sv.getBusiness() != null
                                    && sv.getBusiness().getBusinessName().equals(bNode.path("business_name").asText()))
                            .findFirst().orElse(null);
                    if (customer == null || service == null) return;

                    Appointment a = new Appointment((Customer) customer, service,
                            LocalDate.parse(bNode.path("date").asText()),
                            LocalTime.parse(bNode.path("start").asText()));
                    LocalTime end;
                    try { end = LocalTime.parse(bNode.path("end").asText()); }
                    catch (Exception e) { end = a.getStartTime().plusMinutes(service.getSlotDurationMinutes()); }
                    a.setEndTime(end);
                    // staff assignment
                    String staffEmail = bNode.path("staff_email").asText();
                    userRepository.findAll().stream()
                            .filter(u -> u.getEmail().equalsIgnoreCase(staffEmail))
                            .findFirst()
                            .filter(u -> u instanceof StaffAccount)
                            .ifPresent(u -> a.setStaff(((StaffAccount) u).getStaff()));
                    a.setTotalPrice(bNode.path("price").asDouble());
                    String status = bNode.path("status").asText();
                    if (status.equals("CONFIRMED")) a.setStatus("BOOKED");
                    else if (status.equals("PENDING")) a.setStatus("BOOKED");
                    else a.setStatus(status);
                    appointmentRepository.save(a);
                } catch (Exception ignored) { /* skip malformed row */ }
            });

            // ---------- leave records ----------
            root.path("leaves").forEach(lNode -> {
                try {
                    Staff staff = staffRepository.findAll().stream()
                            .filter(st -> st.getStaffName().equals(lNode.path("staff_name").asText())
                                    && st.getBusiness() != null
                                    && st.getBusiness().getBusinessName().equals(businessNameOf(lNode.path("business_id").asText())))
                            .findFirst().orElse(null);
                    if (staff == null) return;
                    StaffLeave leave = new StaffLeave();
                    leave.setStaff(staff);
                    leave.setDate(LocalDate.parse(lNode.path("start").asText()));
                    leave.setEndDate(LocalDate.parse(lNode.path("end").asText()));
                    leave.setReason(lNode.path("reason").asText());
                    leave.setStatus(lNode.path("status").asText());
                    staffLeaveRepository.save(leave);
                } catch (Exception ignored) { }
            });

            // ---------- pre-claimed vouchers for Ali (demo data for the Vouchers page) ----------
            User ali = userRepository.findAll().stream()
                    .filter(u -> u.getEmail().equalsIgnoreCase("ali@example.com"))
                    .findFirst().orElse(null);
            if (ali instanceof com.hackathon.bookingsystem.entity.Customer aliCustomer) {
                // two active (claimed) — Monday Morning Cleaning + Wednesday Wellness
                voucherRepository.findAll().stream()
                        .filter(pool -> "POOL".equals(pool.getStatus()))
                        .filter(pool -> pool.getTitle().equals("Monday Morning Cleaning")
                                || pool.getTitle().equals("Wednesday Wellness"))
                        .forEach(pool -> {
                            pool.setCustomer(aliCustomer);
                            pool.setStatus("CLAIMED");
                            voucherRepository.save(pool);
                        });
                // one redeemed history row (spa facial, already used)
                voucherRepository.findAll().stream()
                        .filter(pool -> "POOL".equals(pool.getStatus()) && pool.getTitle().equals("First Visit Treat"))
                        .findFirst().ifPresent(pool -> {
                            pool.setCustomer(aliCustomer);
                            pool.setStatus("USED");
                            pool.setRedeemedAt(LocalDate.now().minusDays(3));
                            voucherRepository.save(pool);
                        });
            }

            System.out.println("=== Mock data seeded: " + userRepository.count() + " users, "
                    + businessRepository.count() + " businesses, "
                    + appointmentRepository.count() + " appointments ===");
            System.out.println("=== Logins (password123): aina@dental.com (dental mgr), ali@example.com (customer), hana@dental.com (staff) ===");
        } catch (Exception e) {
            System.out.println("=== Mock data seeding FAILED: " + e.getMessage() + " ===");
            e.printStackTrace();
        }
    }

    private String businessNameOf(String bizId) {
        return switch (bizId) {
            case "biz_dental_001" -> "BrightSmile Dental Clinic";
            case "biz_salon_001" -> "Velvet & Vogue Hair Studio";
            case "biz_hotel_001" -> "The Willow Boutique Hotel";
            case "biz_spa_001" -> "Serene Touch Wellness Spa";
            default -> "";
        };
    }

    /** staff emails in the data already match our StaffAccount emails. */
    private String resolveStaffEmail(JsonNode bNode, JsonNode root) {
        return bNode.path("staff_email").asText("");
    }
}
