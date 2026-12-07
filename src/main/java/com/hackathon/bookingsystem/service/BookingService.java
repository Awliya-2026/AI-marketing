package com.hackathon.bookingsystem.service;

import com.hackathon.bookingsystem.entity.Appointment;
import com.hackathon.bookingsystem.entity.Customer;
import com.hackathon.bookingsystem.entity.User;
import com.hackathon.bookingsystem.repository.AppointmentRepository;
import com.hackathon.bookingsystem.repository.ServiceRepository;
import com.hackathon.bookingsystem.repository.UserRepository;
import com.hackathon.bookingsystem.exception.DoubleBookingException;
import com.hackathon.bookingsystem.exception.NotCustomerException;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

@Service
public class BookingService {

    private final AppointmentRepository appointmentRepository;
    private final ServiceRepository serviceRepository;
    private final UserRepository userRepository;
    private final BookingStatsStore statsStore;
    private TxtFileService txtFileService; // injected via setter (same package, avoids constructor cycle)

    public BookingService(AppointmentRepository appointmentRepository,
                          ServiceRepository serviceRepository,
                          UserRepository userRepository,
                          BookingStatsStore statsStore) {
        this.appointmentRepository = appointmentRepository;
        this.serviceRepository = serviceRepository;
        this.userRepository = userRepository;
        this.statsStore = statsStore;
    }

    @org.springframework.beans.factory.annotation.Autowired
    public void setTxtFileService(TxtFileService txtFileService) {
        this.txtFileService = txtFileService;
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
            throw new DoubleBookingException("That time slot is already booked. Please pick another time.");
        }

        User found = userRepository.findById(customerId)
                .orElseThrow(() -> new IllegalArgumentException("Customer not found: " + customerId));
        if (!(found instanceof Customer customer)) {
            throw new NotCustomerException("Only customer accounts can create bookings");
        }

        Appointment appointment = new Appointment(customer, service, date, time);
        appointment.setEndTime(time.plusMinutes(service.getSlotDurationMinutes()));
        Appointment saved = appointmentRepository.save(appointment);
        // record into the plain-array + file-backed stats store
        statsStore.recordBooking(date.toString());
        // keep the .txt data files in sync (requirement 3)
        if (txtFileService != null) txtFileService.exportAll();
        return saved;
    }

    /** POLYMORPHISM in action: the fee depends on which Service subclass was booked. */
    public double cancelBooking(Long appointmentId) {
        Appointment appointment = appointmentRepository.findById(appointmentId)
                .orElseThrow(() -> new IllegalArgumentException("Appointment not found: " + appointmentId));
        double fee = appointment.getService().calculateCancellationFee(appointment);
        appointment.cancel();
        appointmentRepository.save(appointment);
        if (txtFileService != null) txtFileService.exportAll();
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
