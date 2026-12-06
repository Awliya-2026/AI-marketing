package com.hackathon.bookingsystem.repository;

import com.hackathon.bookingsystem.entity.StaffLeave;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface StaffLeaveRepository extends JpaRepository<StaffLeave, Long> {
    List<StaffLeave> findByStaffBusinessBusinessId(Long businessId);
    List<StaffLeave> findByStaffStaffId(Long staffId);
}
