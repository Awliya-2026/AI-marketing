package com.hackathon.bookingsystem.config;

import com.hackathon.bookingsystem.entity.*;
import com.hackathon.bookingsystem.repository.*;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

@Component
public class DemoDataLoader implements CommandLineRunner {

    private final UserRepository userRepository;
    private final BusinessRepository businessRepository;
    private final ServiceRepository serviceRepository;

    public DemoDataLoader(UserRepository userRepository,
                          BusinessRepository businessRepository,
                          ServiceRepository serviceRepository) {
        this.userRepository = userRepository;
        this.businessRepository = businessRepository;
        this.serviceRepository = serviceRepository;
    }

    @Override
    public void run(String... args) {
        if (userRepository.count() > 0) return; // only seed once

        var owner = userRepository.save(new BusinessOwner("Dr. Aina", "aina@dental.com", "password123"));
        var customer = userRepository.save(new Customer("Ali bin Abu", "ali@example.com", "password123"));

        var clinic = businessRepository.save(new Business("Bright Smile Dental", "DENTAL"));
        clinic.setOwner(owner);
        clinic.setDescription("Friendly dental clinic in Kota Damansara");
        businessRepository.save(clinic);

        // Polymorphic subclasses seeded so the demo shows different fee/slot behaviour
        DentalService cleaning = new DentalService("Teeth Cleaning", "Basic scaling and polish", 120);
        cleaning.setBusiness(clinic);
        serviceRepository.save(cleaning);
        SalonService haircut = new SalonService("Haircut", "Styling included", 45);
        haircut.setBusiness(clinic);
        serviceRepository.save(haircut);

        System.out.println("=== Demo data seeded: login ali@example.com / password123 ===");
    }
}
