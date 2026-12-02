package com.hackathon.bookingsystem.repository;

import com.hackathon.bookingsystem.entity.Service;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ServiceRepository extends JpaRepository<Service, Long> {
    List<Service> findByBusinessBusinessId(Long businessId);
}
