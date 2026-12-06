package com.hackathon.bookingsystem.repository;

import com.hackathon.bookingsystem.entity.Appointment;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

public interface AppointmentRepository extends JpaRepository<Appointment, Long> {

    List<Appointment> findByCustomerUserId(Long customerId);

    List<Appointment> findByStaffStaffId(Long staffId);

    List<Appointment> findByServiceBusinessBusinessId(Long businessId);

    /** Used by the double-booking guard. */
    boolean existsByServiceServiceIdAndAppointmentDateAndStartTimeAndStatusNot(
            Long serviceId, LocalDate date, LocalTime time, String status);

    List<Appointment> findByServiceBusinessBusinessIdAndAppointmentDate(Long businessId, LocalDate date);
}
