package com.hackathon.bookingsystem.repository;

import com.hackathon.bookingsystem.entity.Availability;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;

public interface AvailabilityRepository extends JpaRepository<Availability, Long> {
    List<Availability> findByStaffStaffId(Long staffId);
    List<Availability> findByStaffStaffIdAndDate(Long staffId, LocalDate date);
    void deleteByStaffStaffIdAndDate(Long staffId, LocalDate date);
}
