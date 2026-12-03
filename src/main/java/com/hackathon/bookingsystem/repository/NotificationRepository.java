package com.hackathon.bookingsystem.repository;

import com.hackathon.bookingsystem.entity.Notification;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface NotificationRepository extends JpaRepository<Notification, Long> {
    List<Notification> findByBusinessBusinessIdOrderByCreatedAtDesc(Long businessId);
    long countByBusinessBusinessIdAndIsReadFalse(Long businessId);
}
