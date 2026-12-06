package com.hackathon.bookingsystem.repository;

import com.hackathon.bookingsystem.entity.Promotion;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PromotionRepository extends JpaRepository<Promotion, Long> {
}
