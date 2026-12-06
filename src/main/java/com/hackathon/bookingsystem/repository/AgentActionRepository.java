package com.hackathon.bookingsystem.repository;

import com.hackathon.bookingsystem.entity.AgentAction;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AgentActionRepository extends JpaRepository<AgentAction, Long> {
}
