package com.hackathon.bookingsystem.repository;

import com.hackathon.bookingsystem.entity.Business;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface BusinessRepository extends JpaRepository<Business, Long> {
    List<Business> findByBusinessCategoryContainingIgnoreCase(String category);
    List<Business> findByBusinessNameContainingIgnoreCase(String name);
}
