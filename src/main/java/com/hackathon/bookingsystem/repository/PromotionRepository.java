package com.hackathon.bookingsystem.repository;

import com.hackathon.bookingsystem.entity.Promotion;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface PromotionRepository extends JpaRepository<Promotion, Long> {
    /** promotions whose description embeds the code, e.g. "... | Code: HELLOSMILE | ..." */
    List<Promotion> findByDescriptionContainingIgnoreCase(String codeFragment);
}
