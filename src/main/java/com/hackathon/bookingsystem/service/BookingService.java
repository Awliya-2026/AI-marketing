package com.hackathon.bookingsystem.service;

import com.hackathon.bookingsystem.entity.Appointment;
import com.hackathon.bookingsystem.entity.Customer;
import com.hackathon.bookingsystem.repository.AppointmentRepository;
import com.hackathon.bookingsystem.repository.ServiceRepository;
import com.hackathon.bookingsystem.repository.UserRepository;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

@Service
public class BookingService {

    private final AppointmentRepository appointmentRepository;
    private final ServiceRepository serviceRepository;
    private final UserRepository userRepository;

    public BookingService(AppointmentRepository appointmentRepository,
                          ServiceRepository serviceRepository,
                          UserRepository userRepository) {
        this.appointmentRepository = appointmentRepository;
        this.serviceRepository = serviceRepository;
        this.userRepository = userRepository;
    }

    /**
     * Core booking flow with the double-booking guard.
     * Throws IllegalArgumentException with a friendly message when the slot is taken.
     */
    public Appointment createBooking(Long customerId, Long serviceId, LocalDate date, LocalTime time) {
        com.hackathon.bookingsystem.entity.Service service = serviceRepository.findById(serviceId)
                .orElseThrow(() -> new IllegalArgumentException("Service not found: " + serviceId));

        boolean taken = appointmentRepository
                .existsByServiceServiceIdAndAppointmentDateAndStartTimeAndStatusNot(
                        serviceId, date, time, "CANCELLED");
        if (taken) {
            throw new IllegalStateException("That time slot is already booked. Please pick another time.");
        }

        Customer customer = (Customer) userRepository.findById(customerId)
                .orElseThrow(() -> new IllegalArgumentException("Customer not found: " + customerId));

        Appointment appointment = new Appointment(customer, service, date, time);
        appointment.setEndTime(time.plusMinutes(service.getSlotDurationMinutes()));
        return appointmentRepository.save(appointment);
    }

    /** POLYMORPHISM in action: the fee depends on which Service subclass was booked. */
    public double cancelBooking(Long appointmentId) {
        Appointment appointment = appointmentRepository.findById(appointmentId)
                .orElseThrow(() -> new IllegalArgumentException("Appointment not found: " + appointmentId));
        double fee = appointment.getService().calculateCancellationFee(appointment);
        appointment.cancel();
        appointmentRepository.save(appointment);
        return fee;
    }

    public List<Appointment> getCustomerBookings(Long customerId) {
        return appointmentRepository.findByCustomerUserId(customerId);
    }

    public List<Appointment> getBusinessBookings(Long businessId) {
        return appointmentRepository.findByServiceBusinessBusinessId(businessId);
    }

    /** Full service catalogue — used by the AI agent to match service names to ids. */
    public List<com.hackathon.bookingsystem.entity.Service> listAllServices() {
        return serviceRepository.findAll();
    }
}
