package com.hackathon.bookingsystem.config;

import com.hackathon.bookingsystem.entity.*;
import com.hackathon.bookingsystem.repository.*;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.time.LocalTime;

@Component
public class DemoDataLoader implements CommandLineRunner {

    private final UserRepository userRepository;
    private final BusinessRepository businessRepository;
    private final ServiceRepository serviceRepository;
    private final AppointmentRepository appointmentRepository;
    private final StaffRepository staffRepository;
    private final AvailabilityRepository availabilityRepository;

    public DemoDataLoader(UserRepository userRepository,
                          BusinessRepository businessRepository,
                          ServiceRepository serviceRepository,
                          AppointmentRepository appointmentRepository,
                          StaffRepository staffRepository,
                          AvailabilityRepository availabilityRepository) {
        this.userRepository = userRepository;
        this.businessRepository = businessRepository;
        this.serviceRepository = serviceRepository;
        this.appointmentRepository = appointmentRepository;
        this.staffRepository = staffRepository;
        this.availabilityRepository = availabilityRepository;
    }

    @Override
    public void run(String... args) {
        if (userRepository.count() > 0) return; // only seed once

        var owner = userRepository.save(new BusinessOwner("Dr. Aina", "aina@dental.com", "password123"));

        // several customers for demo filters/lists
        var ali = userRepository.save(new Customer("Ali bin Abu", "ali@example.com", "password123"));
        var sara = userRepository.save(new Customer("Sara Lim", "sara@example.com", "password123"));
        var mei = userRepository.save(new Customer("Mei Ling", "mei@example.com", "password123"));
        var ravi = userRepository.save(new Customer("Ravi Kumar", "ravi@example.com", "password123"));

        var clinic = businessRepository.save(new Business("Bright Smile Dental", "DENTAL"));
        clinic.setOwner(owner);
        clinic.setDescription("Friendly dental clinic in Kota Damansara");
        clinic.setAddress("Lot 12, Jalan PJU 5/11, Kota Damansara, 47810 Petaling Jaya, Selangor");
        clinic.setContactNumber("03-6142 8899");
        clinic.setOperatingHours("Mon-Fri 9:00-18:00, Sat 10:00-14:00, Sun closed");
        clinic.setAboutUs("Bright Smile Dental has served Kota Damansara since 2018. "
                + "Our team of certified dentists focuses on gentle, modern care — from routine cleaning "
                + "to whitening and braces. We believe a dental visit should be calm, clear and comfortable, "
                + "and we use digital X-rays with 90% less radiation. Walk-ins welcome, but booking ahead "
                + "guarantees your slot.");
        businessRepository.save(clinic);

        // staff for calendar filters
        var drHana = staffRepository.save(new Staff("Dr. Hana", "Dentist"));
        var drFarid = staffRepository.save(new Staff("Dr. Farid", "Orthodontist"));
        var nurseJoy = staffRepository.save(new Staff("Nurse Joy", "Dental Nurse"));
        drHana.setBusiness(clinic);
        drFarid.setBusiness(clinic);
        nurseJoy.setBusiness(clinic);
        staffRepository.save(drHana);
        staffRepository.save(drFarid);
        staffRepository.save(nurseJoy);

        // staff login accounts (rank shown under their username in the app)
        userRepository.save(new StaffAccount("Hana", "hana@dental.com", "password123", drHana));
        userRepository.save(new StaffAccount("Farid", "farid@dental.com", "password123", drFarid));
        userRepository.save(new StaffAccount("Joy", "joy@dental.com", "password123", nurseJoy));


        // polymorphic subclasses so the demo shows different fee/slot behaviour
        DentalService cleaning = new DentalService("Teeth Cleaning", "Basic scaling and polish", 120);
        cleaning.setBusiness(clinic);
        cleaning.setImageUrl("https://images.unsplash.com/photo-1588776814546-1ffcf47167ed?w=600");
        serviceRepository.save(cleaning);

        DentalService whitening = new DentalService("Teeth Whitening", "LED whitening, one session", 280);
        whitening.setBusiness(clinic);
        whitening.setImageUrl("https://images.unsplash.com/photo-1606811841689-23dfddce3e95?w=600");
        serviceRepository.save(whitening);

        SalonService haircut = new SalonService("Haircut", "Styling included", 45);
        haircut.setBusiness(clinic);
        serviceRepository.save(haircut);

        // bookings spread across this month and next for the calendar view
        LocalDate today = LocalDate.now();
        saveBooking(ali, cleaning, today, LocalTime.of(10, 0), drHana);
        saveBooking(sara, cleaning, today, LocalTime.of(14, 0), drFarid);
        saveBooking(mei, whitening, today.plusDays(1), LocalTime.of(11, 0), drHana);
        saveBooking(ravi, cleaning, today.plusDays(1), LocalTime.of(16, 0), drHana);
        saveBooking(ali, whitening, today.plusDays(2), LocalTime.of(9, 30), drFarid);
        saveBooking(sara, haircut, today.plusDays(3), LocalTime.of(15, 0), null);
        saveBooking(mei, cleaning, today.plusDays(5), LocalTime.of(10, 0), drHana);
        saveBooking(ravi, whitening, today.plusDays(10), LocalTime.of(13, 0), drFarid);
        saveBooking(ali, cleaning, today.plusMonths(1), LocalTime.of(10, 0), drHana);

        // staff availability windows for the coming week (staff can edit these)
        java.util.List.of(drHana, drFarid).forEach(staff -> {
            for (int i = 0; i < 14; i++) {
                LocalDate d = today.plusDays(i);
                if (d.getDayOfWeek().getValue() >= 6) continue; // weekends off
                for (var window : new LocalTime[][]{{LocalTime.of(9,0), LocalTime.of(12,0)}, {LocalTime.of(14,0), LocalTime.of(18,0)}}) {
                    Availability av = new Availability();
                    av.setStaff(staff);
                    av.setDate(d);
                    av.setFromTime(window[0]);
                    av.setToTime(window[1]);
                    availabilityRepository.save(av);
                }
            }
        });

        System.out.println("=== Demo data seeded: logins ali@example.com | aina@dental.com (password123) ===");
    }

    private void saveBooking(Customer c, Service s, LocalDate date, LocalTime time, Staff staff) {
        Appointment a = new Appointment(c, s, date, time);
        a.setEndTime(time.plusMinutes(s.getSlotDurationMinutes()));
        a.setStaff(staff);
        appointmentRepository.save(a);
    }
}
