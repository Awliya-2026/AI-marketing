package com.hackathon.bookingsystem.controller;

import com.hackathon.bookingsystem.entity.StrictestService;
import com.hackathon.bookingsystem.entity.StrictService;
import com.hackathon.bookingsystem.entity.LenientService;
import com.hackathon.bookingsystem.entity.Service;
import com.hackathon.bookingsystem.repository.BusinessRepository;
import com.hackathon.bookingsystem.repository.ServiceRepository;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/services")
public class ServiceController {

    private final ServiceRepository serviceRepository;
    private final BusinessRepository businessRepository;

    public ServiceController(ServiceRepository serviceRepository, BusinessRepository businessRepository) {
        this.serviceRepository = serviceRepository;
        this.businessRepository = businessRepository;
    }

    @GetMapping("/business/{businessId}")
    public List<Service> listServices(@PathVariable Long businessId) {
        return serviceRepository.findByBusinessBusinessId(businessId);
    }

    /**
     * Creates the right Service subclass based on cancellation policy — this is
     * where the polymorphic objects are born. policy: STRICT | LENIENT | STRICTEST
     */
    @PostMapping
    public Service createService(@RequestBody Map<String, String> body) {
        var business = businessRepository.findById(Long.parseLong(body.get("businessId")))
                .orElseThrow(() -> new IllegalArgumentException("Business not found"));

        String name = body.get("serviceName");
        String desc = body.getOrDefault("description", "");
        double price = Double.parseDouble(body.getOrDefault("price", "0"));
        String policy = body.getOrDefault("policy", body.getOrDefault("category", "LENIENT")).toUpperCase();

        Service service = switch (policy) {
            case "STRICT" -> new StrictService(name, desc, price);
            case "STRICTEST" -> new StrictestService(name, desc, price);
            default -> new LenientService(name, desc, price);
        };
        service.setPolicy(policy);
        service.setBusiness(business);
        return serviceRepository.save(service);
    }
}
