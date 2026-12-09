package com.hackathon.bookingsystem.controller;

import com.hackathon.bookingsystem.entity.Appointment;
import com.hackathon.bookingsystem.entity.Business;
import com.hackathon.bookingsystem.entity.Service;
import com.hackathon.bookingsystem.repository.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.*;

class FeaturesControllerAvailabilityTest {

    private static final Long BUSINESS_ID = 10L;
    private static final Long SERVICE_ID = 20L;
    private static final LocalDate BOOKING_DATE = LocalDate.of(2026, 12, 7);

    private final BusinessRepository businessRepository = mock(BusinessRepository.class);
    private final ServiceRepository serviceRepository = mock(ServiceRepository.class);
    private final AppointmentRepository appointmentRepository = mock(AppointmentRepository.class);
    private final Service service = mock(Service.class);
    private final Business business = mock(Business.class);
    private FeaturesController controller;

    @BeforeEach
    void setUp() {
        controller = new FeaturesController(
                businessRepository,
                serviceRepository,
                appointmentRepository,
                mock(FavouriteRepository.class),
                mock(StaffRepository.class),
                mock(StaffLeaveRepository.class),
                mock(PromotionRepository.class),
                mock(UserRepository.class),
                mock(com.hackathon.bookingsystem.repository.VoucherRepository.class));

        when(serviceRepository.findById(SERVICE_ID)).thenReturn(Optional.of(service));
        when(service.getServiceId()).thenReturn(SERVICE_ID);
        when(service.getSlotDurationMinutes()).thenReturn(45);
        when(service.getBusiness()).thenReturn(business);
        when(business.getBusinessId()).thenReturn(BUSINESS_ID);
        when(business.getOperatingHours()).thenReturn("Mon-Sun 9:00-18:00");
        when(businessRepository.findById(BUSINESS_ID)).thenReturn(Optional.of(business));
    }

    @Test
    void calendarAvailabilityMatchesSlotsForPartiallyBookedDay() {
        Appointment booking = appointment(BOOKING_DATE, LocalTime.of(9, 0), LocalTime.of(9, 45));
        when(appointmentRepository.findByServiceBusinessBusinessId(BUSINESS_ID)).thenReturn(List.of(booking));

        Map<String, Object> calendar = controller.slotCalendar(BUSINESS_ID, SERVICE_ID, 2026, 12);
        Map<?, ?> availablePerDay = (Map<?, ?>) calendar.get("availablePerDay");
        Map<String, Object> day = controller.daySlots(SERVICE_ID, BOOKING_DATE.toString());
        List<?> slots = (List<?>) day.get("slots");
        Map<?, ?> firstSlot = (Map<?, ?>) slots.get(0);
        Map<?, ?> secondSlot = (Map<?, ?>) slots.get(1);

        assertEquals(11, availablePerDay.get(BOOKING_DATE.toString()));
        assertEquals(Boolean.TRUE, firstSlot.get("taken"));
        assertEquals(Boolean.FALSE, secondSlot.get("taken"));
    }

    @Test
    void calendarAndSlotPickerBothMarkFullyBookedDayAsUnavailable() {
        List<Appointment> bookings = new ArrayList<>();
        for (int i = 0; i < 12; i++) {
            LocalTime start = LocalTime.of(9, 0).plusMinutes(45L * i);
            bookings.add(appointment(BOOKING_DATE, start, start.plusMinutes(45)));
        }
        when(appointmentRepository.findByServiceBusinessBusinessId(BUSINESS_ID)).thenReturn(bookings);

        Map<String, Object> calendar = controller.slotCalendar(BUSINESS_ID, SERVICE_ID, 2026, 12);
        Map<?, ?> availablePerDay = (Map<?, ?>) calendar.get("availablePerDay");
        Map<String, Object> day = controller.daySlots(SERVICE_ID, BOOKING_DATE.toString());
        List<?> slots = (List<?>) day.get("slots");

        assertEquals(0, availablePerDay.get(BOOKING_DATE.toString()));
        assertEquals(12, slots.size());
        assertEquals(12, slots.stream()
                .map(slot -> (Map<?, ?>) slot)
                .filter(slot -> Boolean.TRUE.equals(slot.get("taken")))
                .count());
    }

    private Appointment appointment(LocalDate date, LocalTime start, LocalTime end) {
        Appointment appointment = new Appointment();
        appointment.setAppointmentDate(date);
        appointment.setStartTime(start);
        appointment.setEndTime(end);
        appointment.setStatus("BOOKED");
        appointment.setService(service);
        return appointment;
    }
}
