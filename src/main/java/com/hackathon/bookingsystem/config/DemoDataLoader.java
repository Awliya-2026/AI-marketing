package com.hackathon.bookingsystem.config;

import com.hackathon.bookingsystem.entity.*;
import com.hackathon.bookingsystem.repository.*;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

//@Component  // replaced by MockDataLoader
public class DemoDataLoader implements CommandLineRunner {

    private final UserRepository userRepository;
    private final BusinessRepository businessRepository;
    private final ServiceRepository serviceRepository;
    private final AppointmentRepository appointmentRepository;
    private final StaffRepository staffRepository;
    private final AvailabilityRepository availabilityRepository;
    private final PromotionRepository promotionRepository;
    private final NotificationRepository notificationRepository;
    private final VoucherRepository voucherRepository;

    public DemoDataLoader(UserRepository userRepository,
                          BusinessRepository businessRepository,
                          ServiceRepository serviceRepository,
                          AppointmentRepository appointmentRepository,
                          StaffRepository staffRepository,
                          AvailabilityRepository availabilityRepository,
                          PromotionRepository promotionRepository,
                          NotificationRepository notificationRepository,
                          VoucherRepository voucherRepository) {
        this.userRepository = userRepository;
        this.businessRepository = businessRepository;
        this.serviceRepository = serviceRepository;
        this.appointmentRepository = appointmentRepository;
        this.staffRepository = staffRepository;
        this.availabilityRepository = availabilityRepository;
        this.promotionRepository = promotionRepository;
        this.notificationRepository = notificationRepository;
        this.voucherRepository = voucherRepository;
    }

    @Override
    public void run(String... args) {
        normalizeFutureCompletedBookings();
        if (userRepository.count() > 0) return; // only seed once

        // ---------- users ----------
        var owner = userRepository.save(new BusinessOwner("Aina", "aina@dental.com", "password123"));
        var salonOwner = userRepository.save(new BusinessOwner("Nadia", "nadia@salon.com", "password123"));

        var ali = userRepository.save(new Customer("Ali bin Abu", "ali@example.com", "password123"));
        var sara = userRepository.save(new Customer("Sara Lim", "sara@example.com", "password123"));
        var mei = userRepository.save(new Customer("Mei Ling", "mei@example.com", "password123"));
        var ravi = userRepository.save(new Customer("Ravi Kumar", "ravi@example.com", "password123"));

        // ---------- dental clinic ----------
        var clinic = businessRepository.save(new Business("Bright Smile Dental", "DENTAL"));
        clinic.setOwner(owner);
        clinic.setDescription("Friendly dental clinic in Kota Damansara");
        clinic.setAddress("Lot 12, Jalan PJU 5/11, Kota Damansara, 47810 Petaling Jaya, Selangor");
        clinic.setContactNumber("03-6142 8899");
        clinic.setOperatingHours("Mon-Fri 9:00-18:00, Sat 10:00-14:00, Sun closed");
        clinic.setAboutUs("Bright Smile Dental has served Kota Damansara since 2018. "
                + "Our team of certified dentists focuses on gentle, modern care — from routine cleaning "
                + "to whitening and braces. Walk-ins welcome, but booking ahead guarantees your slot.");
        clinic.setImageUrl("https://images.unsplash.com/photo-1629909613654-28e377c37b09?w=800");
        clinic.setMonthlySalesTarget(2500);
        businessRepository.save(clinic);

        var drHana = new Staff("Dr. Hana", "Dentist");
        var drFarid = new Staff("Dr. Farid", "Orthodontist");
        var nurseJoy = new Staff("Nurse Joy", "Dental Nurse");
        for (Staff st : new Staff[]{drHana, drFarid, nurseJoy}) {
            st.setBusiness(clinic);
            staffRepository.save(st);
        }
        userRepository.save(new StaffAccount("Hana", "hana@dental.com", "password123", drHana));
        userRepository.save(new StaffAccount("Farid", "farid@dental.com", "password123", drFarid));
        userRepository.save(new StaffAccount("Joy", "joy@dental.com", "password123", nurseJoy));

        StrictService cleaning = new StrictService("Teeth Cleaning", "Basic scaling and polish", 120);
        cleaning.setBusiness(clinic);
        cleaning.setImageUrl("https://images.unsplash.com/photo-1588776814546-1ffcf47167ed?w=600");
        serviceRepository.save(cleaning);

        StrictService whitening = new StrictService("Teeth Whitening", "LED whitening, one session", 280);
        whitening.setBusiness(clinic);
        whitening.setImageUrl("https://images.unsplash.com/photo-1606811841689-23dfddce3e95?w=600");
        serviceRepository.save(whitening);

        // ---------- salon (second business) ----------
        var salon = businessRepository.save(new Business("Glow Salon", "SALON"));
        salon.setOwner(salonOwner);
        salon.setDescription("Hair, nails and beauty in the heart of Shah Alam");
        salon.setAddress("22, Persiaran Seleri, Seksyen 9, 40000 Shah Alam, Selangor");
        salon.setContactNumber("03-5510 7788");
        salon.setOperatingHours("Tue-Sun 10:00-19:00, Mon closed");
        salon.setAboutUs("Glow Salon is your neighbourhood beauty escape. Our stylists are "
                + "trained in the latest colour and treatment techniques, and we only use "
                + "ammonia-free products. First-time customers get a free consultation.");
        salon.setImageUrl("https://images.unsplash.com/photo-1560066984-138dadb4c035?w=800");
        salon.setMonthlySalesTarget(3000);
        businessRepository.save(salon);

        var styKavitha = new Staff("Kavitha", "Senior Stylist");
        var styZul = new Staff("Zulkifli", "Hair Stylist");
        var nailAina = new Staff("Aina B", "Nail Technician");
        for (Staff st : new Staff[]{styKavitha, styZul, nailAina}) {
            st.setBusiness(salon);
            staffRepository.save(st);
        }
        userRepository.save(new StaffAccount("Kavitha", "kavitha@salon.com", "password123", styKavitha));
        userRepository.save(new StaffAccount("Zul", "zul@salon.com", "password123", styZul));
        userRepository.save(new StaffAccount("Aina B", "ainab@salon.com", "password123", nailAina));

        LenientService haircut = new LenientService("Signature Haircut", "Consultation, wash, cut and style", 65);
        haircut.setBusiness(salon);
        haircut.setImageUrl("https://images.unsplash.com/photo-1562322140-8baeececf3df?w=600");
        serviceRepository.save(haircut);

        LenientService colour = new LenientService("Hair Colouring", "Full colour, ammonia-free", 180);
        colour.setBusiness(salon);
        colour.setImageUrl("https://images.unsplash.com/photo-1492106087820-71f1a00d2b11?w=600");
        serviceRepository.save(colour);

        LenientService manicure = new LenientService("Manicure & Pedicure", "Classic set with polish", 90);
        manicure.setBusiness(salon);
        manicure.setImageUrl("https://images.unsplash.com/photo-1604654894610-df63bc536371?w=600");
        serviceRepository.save(manicure);

        // ---------- bookings spread across days for slot calendar ----------
        LocalDate today = LocalDate.now();
        book(ali, cleaning, today, LocalTime.of(10, 0), drHana);
        book(sara, cleaning, today, LocalTime.of(14, 0), drFarid);
        book(mei, whitening, today, LocalTime.of(11, 0), drHana);
        book(ravi, cleaning, today, LocalTime.of(16, 0), drHana);
        book(ali, whitening, today.plusDays(1), LocalTime.of(9, 30), drFarid);
        book(sara, haircut, today.plusDays(1), LocalTime.of(15, 0), styKavitha);
        book(mei, haircut, today, LocalTime.of(11, 0), styZul);
        book(ravi, colour, today.plusDays(3), LocalTime.of(13, 0), styKavitha);
        book(ali, manicure, today.plusDays(2), LocalTime.of(10, 0), nailAina);
        book(mei, manicure, today, LocalTime.of(16, 0), nailAina);
        book(ali, cleaning, today.plusMonths(1), LocalTime.of(10, 0), drHana);

        // one booking left UNASSIGNED for the AI-assign demo
        Appointment needsStaff = new Appointment(sara, haircut, today.plusDays(2), LocalTime.of(14, 0));
        needsStaff.setEndTime(LocalTime.of(15, 0));
        appointmentRepository.save(needsStaff);

        // ---------- promotions (with business links) ----------
        var promo1 = new Promotion();
        promo1.setTitle("Manic Monday Morning – 20% Off Cleaning");
        promo1.setDescription("Start your week with a brighter smile! 20% off teeth cleaning every Monday morning.");
        promo1.setStartDate(today);
        promo1.setExpiryDate(today.plusDays(30));
        promo1.setStatus("ACTIVE");
        promo1.setBusiness(clinic);
        promotionRepository.save(promo1);

        var promo2 = new Promotion();
        promo2.setTitle("Glow Colour Week – RM50 off any colour");
        promo2.setDescription("Ammonia-free full colour at RM50 off for one week only. Free consultation included!");
        promo2.setStartDate(today);
        promo2.setExpiryDate(today.plusDays(14));
        promo2.setStatus("ACTIVE");
        promo2.setBusiness(salon);
        promotionRepository.save(promo2);

        // ---------- staff availability for the coming week ----------
        for (Staff st : new Staff[]{drHana, drFarid, styKavitha, styZul}) {
            for (int i = 0; i < 14; i++) {
                LocalDate d = today.plusDays(i);
                if (d.getDayOfWeek().getValue() >= 6) continue;
                Availability av = new Availability();
                av.setStaff(st);
                av.setDate(d);
                av.setFromTime(LocalTime.of(9, 0));
                av.setToTime(LocalTime.of(18, 0));
                availabilityRepository.save(av);
            }
        }

        // completed bookings for revenue analytics — ONLY on dates in the past,
        // so no completed appointment can appear in the future (business rule)
        for (int i = 0; i < 12; i++) {
            Appointment done = new Appointment(ali, cleaning, today.minusDays(i + 1L), LocalTime.of(9, 0));
            done.setEndTime(LocalTime.of(9, 45));
            done.setStaff(drHana);
            done.setStatus("COMPLETED");
            appointmentRepository.save(done);
        }
        for (int i = 0; i < 8; i++) {
            Appointment done = new Appointment(sara, haircut, today.minusDays(i + 1L), LocalTime.of(14, 0));
            done.setEndTime(LocalTime.of(15, 0));
            done.setStaff(styKavitha);
            done.setStatus("COMPLETED");
            appointmentRepository.save(done);
        }

        // starter vouchers for Ali (one active, one redeemed for history)
        Voucher v1 = new Voucher();
        v1.setCustomer(ali); v1.setBusiness(salon); v1.setTitle("Glow Colour Week");
        v1.setDescription("RM50 off any colour"); v1.setDiscountValue(50);
        v1.setExpiryDate(today.plusDays(14)); v1.setCode("SGO-10201"); v1.setStatus("CLAIMED");
        voucherRepository.save(v1);
        Voucher v2 = new Voucher();
        v2.setCustomer(ali); v2.setBusiness(clinic); v2.setTitle("Manic Monday Morning");
        v2.setDescription("20% off cleaning"); v2.setDiscountValue(10);
        v2.setExpiryDate(today.minusDays(2)); v2.setCode("SGO-10087"); v2.setStatus("USED");
        v2.setRedeemedAt(today.minusDays(5));
        voucherRepository.save(v2);

        // sample reviews (visible in manager Reviews page)
        java.util.Map<String, Object> r1 = new java.util.HashMap<>();
        r1.put("customer", "Sara Lim"); r1.put("rating", 5);
        r1.put("comment", "Teeth cleaning was painless and quick. Booking through the app was easy!");
        r1.put("date", today.minusDays(3).toString()); r1.put("appointmentId", 0);
        com.hackathon.bookingsystem.controller.ReviewController.addReview(clinic.getBusinessId(), r1);
        java.util.Map<String, Object> r2 = new java.util.HashMap<>();
        r2.put("customer", "Ravi Kumar"); r2.put("rating", 4);
        r2.put("comment", "Good service, had to wait a little but the staff was friendly.");
        r2.put("date", today.minusDays(7).toString()); r2.put("appointmentId", 0);
        com.hackathon.bookingsystem.controller.ReviewController.addReview(clinic.getBusinessId(), r2);
        java.util.Map<String, Object> r3 = new java.util.HashMap<>();
        r3.put("customer", "Mei Ling"); r3.put("rating", 5);
        r3.put("comment", "Kavitha nailed the colour exactly as I asked. Loving my hair!");
        r3.put("date", today.minusDays(2).toString()); r3.put("appointmentId", 0);
        com.hackathon.bookingsystem.controller.ReviewController.addReview(salon.getBusinessId(), r3);

        // notifications for the clinic dashboard
        notificationRepository.save(new Notification(clinic, "BOOKING", "New booking", "Sara Lim booked Teeth Cleaning."));
        notificationRepository.save(new Notification(clinic, "CANCELLATION", "Booking cancelled", "A customer cancelled a whitening appointment."));
        notificationRepository.save(new Notification(salon, "REVIEW", "New 5-star review", "Kavitha received a 5-star review."));

        System.out.println("=== Seeded: dental + salon. Logins (password123): aina@dental.com (owner), hana@dental.com (staff), ali@example.com (customer) ===");
    }

    private void normalizeFutureCompletedBookings() {
        LocalDateTime now = LocalDateTime.now();
        var futureCompleted = appointmentRepository.findAll().stream()
                .filter(appointment -> "COMPLETED".equals(appointment.getStatus()))
                .filter(appointment -> LocalDateTime.of(
                        appointment.getAppointmentDate(),
                        appointment.getEndTime() != null ? appointment.getEndTime() : appointment.getStartTime())
                        .isAfter(now))
                .toList();
        futureCompleted.forEach(appointment -> appointment.setStatus("BOOKED"));
        appointmentRepository.saveAll(futureCompleted);
    }

    private void book(Customer c, Service s, LocalDate date, LocalTime time, Staff staff) {
        Appointment a = new Appointment(c, s, date, time);
        a.setEndTime(time.plusMinutes(s.getSlotDurationMinutes()));
        a.setStaff(staff);
        appointmentRepository.save(a);
    }
}
