package com.hackathon.bookingsystem.repository;

import com.hackathon.bookingsystem.entity.MarketingRecommendation;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface MarketingRecommendationRepository extends JpaRepository<MarketingRecommendation, Long> {
    List<MarketingRecommendation> findByBusinessBusinessIdOrderByCreatedAtDesc(Long businessId);
}
