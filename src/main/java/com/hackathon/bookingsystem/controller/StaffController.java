package com.hackathon.bookingsystem.controller;

import com.hackathon.bookingsystem.entity.Appointment;
import com.hackathon.bookingsystem.entity.Availability;
import com.hackathon.bookingsystem.entity.Staff;
import com.hackathon.bookingsystem.entity.User;
import com.hackathon.bookingsystem.repository.AppointmentRepository;
import com.hackathon.bookingsystem.repository.AvailabilityRepository;
import com.hackathon.bookingsystem.repository.StaffRepository;
import com.hackathon.bookingsystem.repository.UserRepository;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Map;

/**
 * Staff-facing endpoints: availability marking, own schedule, appointment
 * details. Identity resolved from the logged-in StaffAccount.
 */
@RestController
@RequestMapping("/api/staff")
public class StaffController {

    private final StaffRepository staffRepository;
    private final AvailabilityRepository availabilityRepository;
    private final AppointmentRepository appointmentRepository;
    private final UserRepository userRepository;

    public StaffController(StaffRepository staffRepository,
                           AvailabilityRepository availabilityRepository,
                           AppointmentRepository appointmentRepository,
                           UserRepository userRepository) {
        this.staffRepository = staffRepository;
        this.availabilityRepository = availabilityRepository;
        this.appointmentRepository = appointmentRepository;
        this.userRepository = userRepository;
    }

    /** Resolve the Staff profile linked to the logged-in staff account. */
    private Staff staffOf(Long userId) {
        User u = userRepository.findById(userId).orElseThrow();
        if (u instanceof com.hackathon.bookingsystem.entity.StaffAccount sa) {
            return sa.getStaff();
        }
        throw new IllegalArgumentException("This user is not staff");
    }

    /** Profile: name + rank for display. */
    @GetMapping("/me/{userId}")
    public Map<String, Object> me(@PathVariable Long userId) {
        Staff staff = staffOf(userId);
        return Map.of("staffId", staff.getStaffId(), "name", staff.getStaffName(), "rank", staff.getRole());
    }

    /** Mark availability for a specific day (replaces any previous entry for that day). */
    public record AvailabilityRequest(Long userId, String date, String fromTime, String toTime) {
    }

    @PostMapping("/availability")
    public List<Availability> setAvailability(@RequestBody AvailabilityRequest req) {
        Staff staff = staffOf(req.userId());
        LocalDate date = LocalDate.parse(req.date());
        // remove old entries for that day, then add the new window
        availabilityRepository.findByStaffStaffIdAndDate(staff.getStaffId(), date)
                .forEach(availabilityRepository::delete);
        Availability a = new Availability();
        a.setStaff(staff);
        a.setDate(date);
        a.setFromTime(LocalTime.parse(req.fromTime()));
        a.setToTime(LocalTime.parse(req.toTime()));
        a.setAvailable(true);
        availabilityRepository.save(a);
        return availabilityRepository.findByStaffStaffId(staff.getStaffId());
    }

    /** Staff's availability list (their free windows). */
    @GetMapping("/availability/{userId}")
    public List<Availability> myAvailability(@PathVariable Long userId) {
        Staff staff = staffOf(userId);
        return availabilityRepository.findByStaffStaffId(staff.getStaffId());
    }

    /** Staff's schedule: appointments assigned to them. */
    @GetMapping("/schedule/{userId}")
    public List<Appointment> mySchedule(@PathVariable Long userId) {
        Staff staff = staffOf(userId);
        return appointmentRepository.findByStaffStaffId(staff.getStaffId());
    }

    /** Detail of one appointment (customer info included). */
    @GetMapping("/appointment/{appointmentId}")
    public Appointment appointmentDetail(@PathVariable Long appointmentId) {
        return appointmentRepository.findById(appointmentId).orElseThrow();
    }

    /** Staff's day view: all appointments (customer + slot) for one date. Used by the staff AI chat. */
    @GetMapping("/day/{userId}")
    public List<Map<String, Object>> myDay(@PathVariable Long userId, @RequestParam String date) {
        Staff staff = staffOf(userId);
        LocalDate d = LocalDate.parse(date);
        return appointmentRepository.findByStaffStaffId(staff.getStaffId()).stream()
                .filter(a -> d.equals(a.getAppointmentDate()))
                .map(a -> {
                    Map<String, Object> m = new java.util.LinkedHashMap<>();
                    m.put("time", a.getStartTime() + (a.getEndTime() != null ? "-" + a.getEndTime() : ""));
                    m.put("status", a.getStatus());
                    m.put("customer", a.getCustomer() != null ? a.getCustomer().getFullName() : "unassigned customer");
                    m.put("customerPhone", a.getCustomer() != null && a.getCustomer().getPhoneNumber() != null
                            ? a.getCustomer().getPhoneNumber() : "");
                    m.put("service", a.getService() != null ? a.getService().getServiceName() : "");
                    m.put("appointmentId", a.getAppointmentId());
                    return m;
                })
                .sorted(java.util.Comparator.comparing(m -> m.get("time").toString()))
                .toList();
    }

    // ================= STAFF APPROVAL (self-registered staff) =================

    /**
     * Owner approves a pending staff registration: activates the Staff profile
     * and the StaffAccount login. The notification stores the staffId in its message.
     */
    @PutMapping("/approve/{staffId}")
    public Map<String, Object> approveStaff(@PathVariable Long staffId) {
        Staff staff = staffRepository.findById(staffId).orElse(null);
        if (staff == null) return Map.of("error", "Staff not found");
        staff.setStatus("ACTIVE");
        staffRepository.save(staff);
        // activate the linked login account
        userRepository.findAll().stream()
                .filter(u -> u instanceof com.hackathon.bookingsystem.entity.StaffAccount sa
                        && sa.getStaff() != null && sa.getStaff().getStaffId().equals(staffId))
                .forEach(u -> {
                    u.setAccountStatus("ACTIVE");
                    userRepository.save(u);
                });
        return Map.of("approved", true, "staffId", staffId, "name", staff.getStaffName());
    }
}
