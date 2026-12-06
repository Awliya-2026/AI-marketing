package com.hackathon.bookingsystem.repository;

import com.hackathon.bookingsystem.entity.Staff;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface StaffRepository extends JpaRepository<Staff, Long> {
    List<Staff> findByBusinessBusinessId(Long businessId);
}
