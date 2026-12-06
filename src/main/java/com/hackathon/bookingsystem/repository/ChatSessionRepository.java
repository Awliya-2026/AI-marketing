package com.hackathon.bookingsystem.repository;

import com.hackathon.bookingsystem.entity.ChatSession;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ChatSessionRepository extends JpaRepository<ChatSession, Long> {
}
