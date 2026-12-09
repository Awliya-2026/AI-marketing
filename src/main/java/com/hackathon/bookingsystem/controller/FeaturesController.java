package com.hackathon.bookingsystem.controller;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.hackathon.bookingsystem.entity.*;
import com.hackathon.bookingsystem.repository.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.*;
import java.util.stream.Collectors;

/**
 * Cross-cutting customer & manager features: favourites, booking-slot calendar,
 * AI staff assignment, staff leave management.
 */
@RestController
public class FeaturesController {

    private final BusinessRepository businessRepository;
    private final ServiceRepository serviceRepository;
    private final AppointmentRepository appointmentRepository;
    private final FavouriteRepository favouriteRepository;
    private final StaffRepository staffRepository;
    private final StaffLeaveRepository staffLeaveRepository;
    private final PromotionRepository promotionRepository;
    private final UserRepository userRepository;
    private final com.hackathon.bookingsystem.repository.VoucherRepository voucherRepository;

    @Value("${app.ai.base-url}")
    private String baseUrl;
    @Value("${app.ai.api-key}")
    private String apiKey;
    @Value("${app.ai.model}")
    private String model;
    private final ObjectMapper json = new ObjectMapper();
    private final HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(15)).build();

    public FeaturesController(BusinessRepository businessRepository,
                              ServiceRepository serviceRepository,
                              AppointmentRepository appointmentRepository,
                              FavouriteRepository favouriteRepository,
                              StaffRepository staffRepository,
                              StaffLeaveRepository staffLeaveRepository,
                              PromotionRepository promotionRepository,
                              UserRepository userRepository,
                              com.hackathon.bookingsystem.repository.VoucherRepository voucherRepository) {
        this.businessRepository = businessRepository;
        this.serviceRepository = serviceRepository;
        this.appointmentRepository = appointmentRepository;
        this.favouriteRepository = favouriteRepository;
        this.staffRepository = staffRepository;
        this.staffLeaveRepository = staffLeaveRepository;
        this.promotionRepository = promotionRepository;
        this.userRepository = userRepository;
        this.voucherRepository = voucherRepository;
    }

    // ================= FAVOURITES =================

    @PostMapping("/api/favorites/toggle")
    public ResponseEntity<?> toggleFavorite(@RequestBody Map<String, Long> body) {
        Long customerId = body.get("customerId");
        Long businessId = body.get("businessId");
        if (favouriteRepository.existsByCustomerUserIdAndBusinessBusinessId(customerId, businessId)) {
            favouriteRepository.deleteByCustomerUserIdAndBusinessBusinessId(customerId, businessId);
            return ResponseEntity.ok(Map.of("favorited", false));
        }
        Favourite fav = new Favourite();
        fav.setCustomer(customerRef(customerId));
        fav.setBusiness(businessRepository.findById(businessId).orElse(null));
        favouriteRepository.save(fav);
        return ResponseEntity.ok(Map.of("favorited", true));
    }

    private Customer customerRef(Long id) {
        User u = userRepository.findById(id).orElseThrow(() -> new IllegalArgumentException("User not found"));
        if (!(u instanceof Customer customer)) {
            throw new IllegalArgumentException("Only customers can have favourites");
        }
        return customer;
    }

    public record FavoritesResponse(List<Map<String, Object>> businesses) {
    }

    @GetMapping("/api/favorites/{customerId}")
    public List<Map<String, Object>> myFavorites(@PathVariable Long customerId) {
        List<Map<String, Object>> out = new ArrayList<>();
        favouriteRepository.findByCustomerUserId(customerId).forEach(fav -> {
            Business b = fav.getBusiness();
            out.add(Map.of(
                    "favouriteId", fav.getFavouriteId(),
                    "businessId", b.getBusinessId(),
                    "businessName", b.getBusinessName(),
                    "category", b.getBusinessCategory(),
                    "description", b.getDescription() == null ? "" : b.getDescription(),
                    "imageUrl", b.getImageUrl() == null ? "" : b.getImageUrl(),
                    "operatingHours", b.getOperatingHours() == null ? "" : b.getOperatingHours()));
        });
        return out;
    }

    // ================= BOOKING SLOT CALENDAR (customer) =================

    /**
     * Day-by-day availability for one business+service+month:
     * counts taken slots per day, so frontend colours red (full), yellow (one left), gray (closed).
     */
    @GetMapping("/api/slots/calendar")
    public Map<String, Object> slotCalendar(@RequestParam Long businessId,
                                            @RequestParam Long serviceId,
                                            @RequestParam int year,
                                            @RequestParam int month) {
        Service service = serviceRepository.findById(serviceId).orElseThrow();
        int slotMinutes = service.getSlotDurationMinutes();

        List<Appointment> booked = appointmentRepository
                .findByServiceBusinessBusinessId(businessId).stream()
                .filter(a -> a.getService() != null && a.getService().getServiceId().equals(serviceId)
                        && !"CANCELLED".equals(a.getStatus()))
                .toList();

        String prefix = String.format("%04d-%02d", year, month);
        Map<String, Integer> takenPerDay = new TreeMap<>();
        Map<String, Integer> availablePerDay = new TreeMap<>();
        booked.forEach(a -> {
            String d = a.getAppointmentDate().toString();
            if (d.startsWith(prefix)) takenPerDay.merge(d, 1, Integer::sum);
        });

        Business biz = businessRepository.findById(businessId).orElseThrow();
        LocalDate firstDay = LocalDate.of(year, month, 1);
        int daysInMonth = firstDay.lengthOfMonth();
        for (int day = 1; day <= daysInMonth; day++) {
            LocalDate date = firstDay.withDayOfMonth(day);
            // off day / half day from the structured schedule (only when configured)
            boolean scheduleConfigured = biz.getOpenDays() != null && !biz.getOpenDays().isBlank()
                    || (biz.getDayStartTime() != null && biz.getDayEndTime() != null);
            LocalTime[] window = scheduleConfigured ? openingWindow(biz, date) : null;
            if (scheduleConfigured && window == null) {
                availablePerDay.put(date.toString(), 0); // closed that weekday
                continue;
            }
            List<LocalTime[]> bookedWindows = booked.stream()
                    .filter(a -> a.getAppointmentDate().equals(date))
                    .map(a -> {
                        LocalTime start = a.getStartTime();
                        LocalTime end = a.getEndTime() != null
                                ? a.getEndTime()
                                : start.plusMinutes(slotMinutes);
                        return new LocalTime[]{start, end};
                    })
                    .toList();
            long freeSlots = candidateSlotTimes(service).stream()
                    .filter(start -> window == null || (!start.isBefore(window[0]) && start.plusMinutes(slotMinutes).isBefore(window[1].plusMinutes(1))))
                    .filter(start -> !isSlotTaken(start, slotMinutes, bookedWindows))
                    .count();
            availablePerDay.put(date.toString(), (int) freeSlots);
        }

        Map<String, Object> out = new HashMap<>();
        out.put("slotMinutes", slotMinutes);
        out.put("operatingHours", biz.getOperatingHours() == null ? "Mon-Sun 9:00 AM-6:00 PM" : biz.getOperatingHours());
        out.put("takenPerDay", takenPerDay);
        out.put("availablePerDay", availablePerDay);
        // days closed by the weekly schedule (off days) — clients show "closed", not "full"
        java.util.Set<String> closedDays = new java.util.TreeSet<>();
        boolean scheduleConfigured = biz.getOpenDays() != null && !biz.getOpenDays().isBlank()
                || (biz.getDayStartTime() != null && biz.getDayEndTime() != null);
        if (scheduleConfigured) {
            for (int day = 1; day <= daysInMonth; day++) {
                LocalDate date = firstDay.withDayOfMonth(day);
                if (openingWindow(biz, date) == null) closedDays.add(date.toString());
            }
        }
        out.put("closedDays", closedDays);
        return out;
    }

    /** Free slots for one specific day (customer picks from these). */
    @GetMapping("/api/slots/day")
    public Map<String, Object> daySlots(@RequestParam Long serviceId, @RequestParam String date) {
        Service service = serviceRepository.findById(serviceId).orElseThrow();
        LocalDate d = LocalDate.parse(date);
        int slotMinutes = service.getSlotDurationMinutes();
        Long businessId = service.getBusiness().getBusinessId();

        // reuse the same data path as the calendar (proven correct): all business bookings, filtered here
        List<Appointment> businessBookingsAll = appointmentRepository.findByServiceBusinessBusinessId(businessId);
        // bookings that overlap the day, with their exact windows (a booking may start off-grid)
        List<LocalTime[]> bookedWindows = businessBookingsAll.stream()
                .filter(a -> a.getService() != null && a.getService().getServiceId().equals(serviceId)
                        && a.getAppointmentDate().equals(d)
                        && !"CANCELLED".equals(a.getStatus()))
                .map(a -> {
                    LocalTime st = a.getStartTime();
                    LocalTime en = a.getEndTime() != null ? a.getEndTime() : st.plusMinutes(slotMinutes);
                    return new LocalTime[]{st, en};
                })
                .collect(Collectors.toList());

        List<Map<String, Object>> slots = new ArrayList<>();
        // business opening window for THIS weekday: off days get no slots, half days cut the range.
        // Only trust the structured schedule when openDays/dayStartTime are actually configured;
        // otherwise fall back to the service's own slot schedule (no window filter).
        Business biz = service.getBusiness();
        boolean scheduleConfigured = biz != null && (biz.getOpenDays() != null && !biz.getOpenDays().isBlank()
                || (biz.getDayStartTime() != null && biz.getDayEndTime() != null));
        LocalTime[] window = scheduleConfigured ? openingWindow(biz, d) : null;
        boolean closed = scheduleConfigured && window == null;
        for (LocalTime t : candidateSlotTimes(service)) {
            if (closed) break; // off day: no slots at all
            if (window != null) {
                LocalTime slotEnd = t.plusMinutes(slotMinutes);
                if (t.isBefore(window[0]) || slotEnd.isAfter(window[1])) continue; // outside today's hours
            }
            Map<String, Object> slot = new HashMap<>();
            slot.put("time", t.toString());
            slot.put("taken", isSlotTaken(t, slotMinutes, bookedWindows));
            slots.add(slot);
        }
        return Map.of("date", date, "slotMinutes", slotMinutes, "slots", slots,
                "closed", closed,
                "multiDayAllowed", service.isMultiDayAllowed(), "multiDayLimit", service.getMultiDayLimit());
    }

    private boolean isSlotTaken(LocalTime start, int slotMinutes, List<LocalTime[]> bookedWindows) {
        if (slotMinutes >= 24 * 60) return !bookedWindows.isEmpty();
        LocalTime end = start.plusMinutes(slotMinutes);
        return bookedWindows.stream().anyMatch(window ->
                start.isBefore(window[1]) && end.isAfter(window[0]));
    }

    private List<LocalTime> candidateSlotTimes(Service service) {
        int slotMinutes = service.getSlotDuration();
        if (service.isMultiDayAllowed()) {
            return List.of(service.getSlotStartTime()); // one check-in slot per day
        }
        if (slotMinutes <= 0) return List.of();

        Business biz = service.getBusiness();
        LocalTime breakStart = biz != null ? biz.getBreakStart() : null;
        LocalTime breakEnd = biz != null ? biz.getBreakEnd() : null;

        List<LocalTime> times = new ArrayList<>();
        LocalTime time = service.getSlotStartTime();
        LocalTime lastStart = service.getSlotEndTime().minusMinutes(slotMinutes);
        while (!time.isAfter(lastStart)) {
            LocalTime slotEnd = time.plusMinutes(slotMinutes);
            boolean inBreak = breakStart != null && breakEnd != null
                    && time.isBefore(breakEnd) && slotEnd.isAfter(breakStart);
            if (!inBreak) times.add(time);
            time = time.plusMinutes(slotMinutes);
        }
        return times;
    }

    /**
     * Per-day opening window from the business structured schedule:
     * openDays (operating days), dayStartTime/dayEndTime, halfDays with
     * halfDayStartTime/halfDayEndTime (close early or start late).
     * Returns [open, close] or null when the day is closed (off day).
     */
    static LocalTime[] openingWindow(Business biz, LocalDate date) {
        if (biz == null) return null;
        String day = date.getDayOfWeek().toString(); // "MONDAY"...
        String openDays = biz.getOpenDays();
        if (openDays != null && !openDays.isBlank()) {
            boolean open = false;
            for (String d : openDays.split(",")) {
                if (d.trim().equalsIgnoreCase(day)) { open = true; break; }
            }
            if (!open) return null; // off day
        }
        boolean half = false;
        if (biz.getHalfDays() != null && !biz.getHalfDays().isBlank()) {
            for (String d : biz.getHalfDays().split(",")) {
                if (d.trim().equalsIgnoreCase(day)) { half = true; break; }
            }
        }
        LocalTime start = half && biz.getHalfDayStartTime() != null ? biz.getHalfDayStartTime() : biz.getDayStartTime();
        LocalTime end = half && biz.getHalfDayEndTime() != null ? biz.getHalfDayEndTime() : biz.getDayEndTime();
        if (start == null || end == null) return null; // no structured times set: fall back to service schedule
        return new LocalTime[]{start, end};
    }

    /**
     * AI Service Generator: the manager describes a service they want to offer
     * (including how its slots should work). The AI returns a complete proposal —
     * service details plus its slot schedule — which the manager reviews, edits,
     * and adds. Used by the "Add a service" form.
     */
    @PostMapping("/api/owner/service-ai/{businessId}")
    public ResponseEntity<?> serviceAi(@PathVariable Long businessId, @RequestBody Map<String, String> body) {
        Business biz = businessRepository.findById(businessId).orElse(null);
        if (biz == null) return ResponseEntity.badRequest().body(Map.of("error", "Business not found"));
        String description = body.getOrDefault("description", "");
        if (description == null || description.isBlank()) {
            return ResponseEntity.badRequest().body(Map.of("error", "Describe the service you want first."));
        }

        String prompt = """
                You help a manager of "%s" (industry: %s) define a new service to offer.
                Operating hours: %s. Current break window: %s.
                Manager's request: "%s"

                Respond with ONLY a JSON object (no markdown):
                {"serviceName": "...", "serviceDescription": "one sentence",
                 "price": <number in MYR>, "policy": "STRICT|LENIENT|STRICTEST",
                 "startTime": "HH:MM", "endTime": "HH:MM", "durationMinutes": <number>,
                 "breakStart": "HH:MM or null", "breakEnd": "HH:MM or null",
                 "multiDayAllowed": <true/false>, "multiDayLimit": <number>,
                 "explanation": "one short sentence"}

                Rules:
                - policy is the cancellation policy: STRICT (50% fee within 24h, healthcare style),
                  LENIENT (flat RM10 same-day, salon style), STRICTEST (full charge within 48h, overnight style).
                - price from the manager's request if given, else a sensible Malaysian price.
                - startTime/endTime/durationMinutes define the slot schedule; honour the manager's wording
                  (e.g. "90-minute slots from 10am to 7pm" becomes startTime 10:00, endTime 19:00, 90 minutes).
                - If a lunch/break time is mentioned, set breakStart/breakEnd; otherwise null.
                - multiDayAllowed true only for overnight-style services (hotel rooms, car rental) or when requested.
                """;

        try {
            String llm = callLlm(prompt.formatted(
                    biz.getBusinessName(), biz.getBusinessCategory(),
                    biz.getOperatingHours() == null ? "not set" : biz.getOperatingHours(),
                    (biz.getBreakStart() == null ? "none" : biz.getBreakStart() + "-" + biz.getBreakEnd()),
                    description.replace("\"", "'")));
            int a = llm.indexOf('{'), b = llm.lastIndexOf('}');
            if (a < 0 || b <= a) throw new IllegalStateException("AI did not return a JSON object");
            return ResponseEntity.ok(llm.substring(a, b + 1));
        } catch (Exception e) {
            return ResponseEntity.status(502).body(Map.of("error", "AI service generator unavailable: " + e.getMessage()));
        }
    }

    /** Preview generated slots for a proposed configuration (before saving). */
    @PostMapping("/api/owner/slot-preview")
    public ResponseEntity<?> slotPreview(@RequestBody Map<String, Object> body) {
        try {
            int duration = Integer.parseInt(body.getOrDefault("duration", "60").toString());
            String start = body.getOrDefault("startTime", "09:00").toString();
            String end = body.getOrDefault("endTime", "18:00").toString();
            String breakStart = body.get("breakStart") == null ? null : body.get("breakStart").toString();
            String breakEnd = body.get("breakEnd") == null ? null : body.get("breakEnd").toString();

            List<String> slots = new ArrayList<>();
            if (duration >= 24 * 60 || Boolean.parseBoolean(body.getOrDefault("multiDay", "false").toString())) {
                slots.add(start + " (check-in)");
            } else {
                LocalTime time = LocalTime.parse(start);
                LocalTime lastStart = LocalTime.parse(end).minusMinutes(duration);
                while (!time.isAfter(lastStart)) {
                    LocalTime slotEnd = time.plusMinutes(duration);
                    boolean inBreak = breakStart != null && breakEnd != null && !breakStart.isBlank() && !breakEnd.isBlank()
                            && time.isBefore(LocalTime.parse(breakEnd)) && slotEnd.isAfter(LocalTime.parse(breakStart));
                    if (!inBreak) slots.add(time.toString());
                    time = time.plusMinutes(duration);
                }
            }
            return ResponseEntity.ok(Map.of("slots", slots));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of("error", "Invalid schedule configuration: " + e.getMessage()));
        }
    }

    /**
     * AI Schedule Generator: the manager describes how the slots should work
     * (e.g. "45-minute slots from 8am to 5pm, lunch break 1-2pm"). The AI returns
     * a structured proposal the manager can review, edit, then publish.
     */
    @PostMapping("/api/owner/schedule-ai/{businessId}")
    public ResponseEntity<?> scheduleAi(@PathVariable Long businessId, @RequestBody Map<String, String> body) {
        Business biz = businessRepository.findById(businessId).orElse(null);
        if (biz == null) return ResponseEntity.badRequest().body(Map.of("error", "Business not found"));
        String description = body.getOrDefault("description", "");
        if (description == null || description.isBlank()) {
            return ResponseEntity.badRequest().body(Map.of("error", "Describe the schedule you want first."));
        }

        String prompt = """
                You configure booking schedules for a business: "%s" (industry: %s).
                Operating hours: %s. Current break window: %s.
                Manager's request: "%s"

                Respond with ONLY a JSON object (no markdown):
                {"startTime": "HH:MM", "endTime": "HH:MM", "durationMinutes": <number>,
                 "breakStart": "HH:MM or null", "breakEnd": "HH:MM or null",
                 "multiDayAllowed": <true/false>, "multiDayLimit": <number>,
                 "explanation": "one short sentence explaining the choice"}

                Rules:
                - startTime/endTime are the daily booking window.
                - If the manager mentions a lunch/break time, set breakStart/breakEnd to it; otherwise null.
                - multiDayAllowed true only for overnight-style businesses (hotel, car rental) or when explicitly requested; multiDayLimit is the max days (0 = unlimited).
                - durationMinutes is one slot's length; use the manager's number if given, else a sensible default.
                """;

        try {
            String llm = callLlm(prompt.formatted(
                    biz.getBusinessName(), biz.getBusinessCategory(),
                    biz.getOperatingHours() == null ? "not set" : biz.getOperatingHours(),
                    (biz.getBreakStart() == null ? "none" : biz.getBreakStart() + "-" + biz.getBreakEnd()),
                    description.replace("\"", "'")));
            int a = llm.indexOf('{'), b = llm.lastIndexOf('}');
            if (a < 0 || b <= a) throw new IllegalStateException("AI did not return a JSON object");
            return ResponseEntity.ok(llm.substring(a, b + 1));
        } catch (Exception e) {
            return ResponseEntity.status(502).body(Map.of("error", "AI schedule generator unavailable: " + e.getMessage()));
        }
    }

    /** Publish a schedule: applies a (possibly AI-generated, manager-edited) config to a service + business break. */
    @PutMapping("/api/owner/schedule/{serviceId}")
    public ResponseEntity<?> publishSchedule(@PathVariable Long serviceId, @RequestBody Map<String, Object> body) {
        Service service = serviceRepository.findById(serviceId).orElse(null);
        if (service == null) return ResponseEntity.badRequest().body(Map.of("error", "Service not found"));
        Business biz = service.getBusiness();
        try {
            service.setSlotDuration(Integer.parseInt(body.getOrDefault("durationMinutes", "60").toString()));
            service.setSlotStartTime(LocalTime.parse(body.getOrDefault("startTime", "09:00").toString()));
            service.setSlotEndTime(LocalTime.parse(body.getOrDefault("endTime", "18:00").toString()));
            service.setMultiDayAllowed(Boolean.parseBoolean(body.getOrDefault("multiDayAllowed", "false").toString()));
            service.setMultiDayLimit(Integer.parseInt(body.getOrDefault("multiDayLimit", "0").toString()));
            serviceRepository.save(service);

            String bs = body.get("breakStart") == null ? null : body.get("breakStart").toString();
            String be = body.get("breakEnd") == null ? null : body.get("breakEnd").toString();
            if (bs != null && be != null && !bs.isBlank() && !be.isBlank() && !bs.equals("null")) {
                biz.setBreakStart(LocalTime.parse(bs));
                biz.setBreakEnd(LocalTime.parse(be));
                businessRepository.save(biz);
            }
            return ResponseEntity.ok(Map.of("published", true, "service", service.getServiceName()));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of("error", "Invalid schedule: " + e.getMessage()));
        }
    }

    @GetMapping("/api/owner/schedule/{serviceId}")
    public ResponseEntity<?> getSchedule(@PathVariable Long serviceId) {
        Service service = serviceRepository.findById(serviceId).orElse(null);
        if (service == null) return ResponseEntity.badRequest().body(Map.of("error", "Service not found"));
        Business biz = service.getBusiness();
        Map<String, Object> out = new HashMap<>();
        out.put("startTime", service.getSlotStartTime().toString());
        out.put("endTime", service.getSlotEndTime().toString());
        out.put("durationMinutes", service.getSlotDuration());
        out.put("multiDayAllowed", service.isMultiDayAllowed());
        out.put("multiDayLimit", service.getMultiDayLimit());
        out.put("breakStart", biz.getBreakStart() == null ? "" : biz.getBreakStart().toString());
        out.put("breakEnd", biz.getBreakEnd() == null ? "" : biz.getBreakEnd().toString());
        return ResponseEntity.ok(out);
    }

    // ================= AI STAFF ASSIGNMENT (manager) =================

    /**
     * AI picks the best staff for an unassigned booking, considering approved
     * leave (MC/family issue) so unavailable staff are skipped.
     */
    @PostMapping("/api/owner/ai-assign/{appointmentId}")
    public ResponseEntity<?> aiAssign(@PathVariable Long appointmentId) {
        Appointment a = appointmentRepository.findById(appointmentId).orElse(null);
        if (a == null) return ResponseEntity.badRequest().body(Map.of("error", "Appointment not found"));
        if (a.getService() == null) return ResponseEntity.badRequest().body(Map.of("error", "No service on appointment"));

        Long businessId = a.getService().getBusiness().getBusinessId();
        List<Staff> staffList = staffRepository.findByBusinessBusinessId(businessId);
        if (staffList.isEmpty()) return ResponseEntity.badRequest().body(Map.of("error", "No staff registered"));

        LocalDate date = a.getAppointmentDate();

        // staff on approved leave that day are excluded
        Set<Long> onLeave = new HashSet<>();
        staffLeaveRepository.findByStaffBusinessBusinessId(businessId).stream()
                .filter(l -> "APPROVED".equals(l.getStatus()))
                .filter(l -> !date.isBefore(l.getDate()) && (l.getEndDate() == null || !date.isAfter(l.getEndDate())))
                .forEach(l -> onLeave.add(l.getStaff().getStaffId()));

        // workload per staff that day
        Map<Long, Integer> load = new HashMap<>();
        appointmentRepository.findByServiceBusinessBusinessIdAndAppointmentDate(businessId, date).stream()
                .filter(x -> !"CANCELLED".equals(x.getStatus()) && x.getStaff() != null)
                .forEach(x -> load.merge(x.getStaff().getStaffId(), 1, Integer::sum));

        // ask AI to choose among eligible staff
        List<Map<String, Object>> eligible = new ArrayList<>();
        for (Staff st : staffList) {
            if (onLeave.contains(st.getStaffId())) continue;
            Map<String, Object> info = new HashMap<>();
            info.put("staffId", st.getStaffId());
            info.put("name", st.getStaffName());
            info.put("role", st.getRole());
            info.put("loadThatDay", load.getOrDefault(st.getStaffId(), 0));
            eligible.add(info);
        }
        if (eligible.isEmpty()) {
            return ResponseEntity.ok(Map.of("assigned", false,
                    "message", "All staff are on approved leave that day. Reschedule the appointment instead."));
        }

        try {
            String prompt = """
                    Booking: %s on %s at %s.
                    Eligible staff (JSON): %s
                    Pick the best staffId: prefer matching role to the service and balancing workload.
                    Respond ONLY: {"staffId": <number>, "reason": "short reason"}
                    """.formatted(
                    a.getService().getServiceName(), date, a.getStartTime(),
                    json.writeValueAsString(eligible));
            String resp = callLlm(prompt);
            JsonNode node = json.readTree(resp);
            int staffId = node.path("staffId").asInt();
            String reason = node.path("reason").asText("");
            Staff chosen = staffRepository.findById((long) staffId).orElse(null);
            if (chosen == null) throw new IllegalStateException("AI picked unknown staff");
            a.setStaff(chosen);
            appointmentRepository.save(a);
            return ResponseEntity.ok(Map.of("assigned", true, "staffName", chosen.getStaffName(),
                    "role", chosen.getRole(), "reason", reason));
        } catch (Exception e) {
            // fallback: least-loaded eligible staff
            Staff fallback = eligible.stream()
                    .min(Comparator.comparingInt(m -> (int) m.get("loadThatDay")))
                    .map(m -> staffRepository.findById((Long) m.get("staffId")).orElse(null))
                    .orElse(null);
            if (fallback == null) return ResponseEntity.status(502).body(Map.of("error", e.getMessage()));
            a.setStaff(fallback);
            appointmentRepository.save(a);
            return ResponseEntity.ok(Map.of("assigned", true, "staffName", fallback.getStaffName(),
                    "role", fallback.getRole(), "reason", "AI unavailable — assigned least-loaded staff as fallback"));
        }
    }

    private String callLlm(String prompt) throws Exception {
        String body = json.writeValueAsString(Map.of(
                "model", model,
                "messages", List.of(Map.of("role", "user", "content", prompt)),
                "temperature", 0.2));
        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(baseUrl + "/chat/completions"))
                .header("Authorization", "Bearer " + apiKey)
                .header("Content-Type", "application/json")
                .timeout(Duration.ofSeconds(45))
                .POST(HttpRequest.BodyPublishers.ofString(body))
                .build();
        HttpResponse<String> response = http.send(request, HttpResponse.BodyHandlers.ofString());
        JsonNode root = json.readTree(response.body());
        String content = root.path("choices").path(0).path("message").path("content").asText();
        int start = content.indexOf('{');
        int end = content.lastIndexOf('}');
        return (start >= 0 && end > start) ? content.substring(start, end + 1) : "{}";
    }

    // ================= STAFF LEAVE (manager approves) =================

    public record LeaveRequest(Long staffId, String date, String endDate, String reason, Boolean reportedByManager) {
    }

    @PostMapping("/api/owner/leave")
    public ResponseEntity<?> reportLeave(@RequestBody LeaveRequest req) {
        Staff staff = staffRepository.findById(req.staffId()).orElse(null);
        if (staff == null) return ResponseEntity.badRequest().body(Map.of("error", "Staff not found"));
        StaffLeave leave = new StaffLeave();
        leave.setStaff(staff);
        leave.setDate(LocalDate.parse(req.date()));
        leave.setEndDate(req.endDate() == null || req.endDate().isBlank() ? LocalDate.parse(req.date()) : LocalDate.parse(req.endDate()));
        leave.setReason(req.reason());
        // Manager-recorded leave is authoritative: auto-APPROVED, no pending state.
        // Staff-reported leave goes through the manager approval flow.
        boolean byManager = req.reportedByManager() == null || Boolean.TRUE.equals(req.reportedByManager());
        leave.setStatus(byManager ? "APPROVED" : "PENDING");
        return ResponseEntity.ok(staffLeaveRepository.save(leave));
    }


    /**
     * Leave detail: exact range, duration in days, reason and status —
     * for the manager to click and view any leave record.
     */
    @GetMapping("/api/owner/leave-detail/{leaveId}")
    public ResponseEntity<?> leaveDetail(@PathVariable Long leaveId) {
        StaffLeave l = staffLeaveRepository.findById(leaveId).orElse(null);
        if (l == null) return ResponseEntity.badRequest().body(Map.of("error", "Leave not found"));
        LocalDate start = l.getDate();
        LocalDate end = l.getEndDate() == null ? start : l.getEndDate();
        long days = java.time.temporal.ChronoUnit.DAYS.between(start, end) + 1;
        Map<String, Object> out = new HashMap<>();
        out.put("leaveId", l.getLeaveId());
        out.put("staffName", l.getStaff().getStaffName());
        out.put("role", l.getStaff().getRole());
        out.put("startDate", start.toString());
        out.put("endDate", end.toString());
        out.put("durationDays", days);
        out.put("type", days == 1 ? "Single day" : "Multi-day range");
        out.put("reason", l.getReason() == null ? "" : l.getReason());
        out.put("status", l.getStatus());
        out.put("recordedSource", "APPROVED".equals(l.getStatus()) && l.getReason() != null ? "manager" : "staff" );
        return ResponseEntity.ok(out);
    }

    @GetMapping("/api/owner/leave/{businessId}")
    public List<StaffLeave> listLeave(@PathVariable Long businessId) {
        return staffLeaveRepository.findByStaffBusinessBusinessId(businessId);
    }

    @PutMapping("/api/owner/leave/{leaveId}/status")
    public ResponseEntity<?> decideLeave(@PathVariable Long leaveId, @RequestBody Map<String, String> body) {
        StaffLeave leave = staffLeaveRepository.findById(leaveId).orElse(null);
        if (leave == null) return ResponseEntity.badRequest().body(Map.of("error", "Leave not found"));
        String status = body.get("status").toUpperCase();
        if (!List.of("APPROVED", "REJECTED").contains(status)) {
            return ResponseEntity.badRequest().body(Map.of("error", "Invalid status"));
        }
        leave.setStatus(status);
        return ResponseEntity.ok(staffLeaveRepository.save(leave));
    }

    /** Staff reports their own unavailable day. */
    @PostMapping("/api/staff/unavailable")
    public ResponseEntity<?> reportUnavailable(@RequestBody LeaveRequest req) {
        Staff staff = staffRepository.findById(req.staffId()).orElse(null);
        if (staff == null) return ResponseEntity.badRequest().body(Map.of("error", "Staff not found"));
        StaffLeave leave = new StaffLeave();
        leave.setStaff(staff);
        leave.setDate(LocalDate.parse(req.date()));
        leave.setEndDate(req.endDate() == null || req.endDate().isBlank() ? LocalDate.parse(req.date()) : LocalDate.parse(req.endDate()));
        leave.setReason(req.reason() == null ? "Unavailable" : req.reason());
        leave.setStatus("PENDING");
        return ResponseEntity.ok(staffLeaveRepository.save(leave));
    }

    @GetMapping("/api/staff/unavailable/{staffId}")
    public List<StaffLeave> myUnavailable(@PathVariable Long staffId) {
        return staffLeaveRepository.findByStaffStaffId(staffId);
    }

    /** Staff withdraws their own PENDING request (accidental submissions). Marked WITHDRAWN, kept for the record. */
    @DeleteMapping("/api/staff/unavailable/{leaveId}")
    public ResponseEntity<?> withdrawUnavailable(@PathVariable Long leaveId) {
        StaffLeave leave = staffLeaveRepository.findById(leaveId).orElse(null);
        if (leave == null) return ResponseEntity.badRequest().body(Map.of("error", "Request not found"));
        if (!"PENDING".equals(leave.getStatus()) && !"WITHDRAWN".equals(leave.getStatus())) {
            return ResponseEntity.badRequest().body(Map.of("error", "Only pending or withdrawn requests can be removed (this one is " + leave.getStatus() + ")"));
        }
        // PENDING → WITHDRAWN (kept for the record); WITHDRAWN → fully removed (cleanup)
        if ("WITHDRAWN".equals(leave.getStatus())) {
            staffLeaveRepository.delete(leave);
            return ResponseEntity.ok(Map.of("withdrawn", true, "removed", true));
        }
        leave.setStatus("WITHDRAWN");
        staffLeaveRepository.save(leave);
        return ResponseEntity.ok(Map.of("withdrawn", true));
    }

    // ================= PROMOTIONS with business name =================

    @GetMapping("/api/owner/public-promotions")
    public List<Map<String, Object>> publicPromotions(@RequestParam(required = false) Long customerId,
                                                      @RequestParam(required = false, defaultValue = "false") Boolean claimableOnly) {
        LocalDate today = LocalDate.now();
        // promotions this customer already claimed (voucher still active) are hidden from their claim list;
        // other customers still see them
        Set<String> claimedKeys = new HashSet<>();
        if (customerId != null) {
            voucherRepository.findByCustomerUserId(customerId).stream()
                    .filter(v -> !"USED".equals(v.getStatus()) && !"EXPIRED".equals(v.getStatus()))
                    .forEach(v -> claimedKeys.add(v.getTitle() + "::" + (v.getBusiness() != null ? v.getBusiness().getBusinessId() : 0)));
        }
        // when listing CLAIMABLE promos (Vouchers page), only voucher-backed ones qualify
        java.util.Set<String> voucherBacked = new HashSet<>();
        if (claimableOnly) {
            voucherRepository.findAll().stream()
                    .filter(v -> "POOL".equals(v.getStatus()))
                    .forEach(v -> voucherBacked.add(v.getTitle() + "::" + (v.getBusiness() != null ? v.getBusiness().getBusinessId() : 0)));
        }
        List<Map<String, Object>> out = new ArrayList<>();
        promotionRepository.findAll().stream()
                .filter(p -> "ACTIVE".equals(p.getStatus()))
                .filter(p -> p.getExpiryDate() == null || !p.getExpiryDate().isBefore(today))
                .filter(p -> !claimedKeys.contains(p.getTitle() + "::" + (p.getBusiness() != null ? p.getBusiness().getBusinessId() : 0)))
                .filter(p -> !claimableOnly || voucherBacked.contains(p.getTitle() + "::" + (p.getBusiness() != null ? p.getBusiness().getBusinessId() : 0)))
                .forEach(p -> {
                    // extract the advertised code from the description ("... | Code: XXX | ..."), if any
                    String code = "";
                    if (p.getDescription() != null) {
                        java.util.regex.Matcher cm = java.util.regex.Pattern
                                .compile("Code:\\s*([A-Za-z0-9-]+)").matcher(p.getDescription());
                        if (cm.find()) code = cm.group(1);
                    }
                    out.add(Map.of(
                            "promotionId", p.getPromotionId(),
                            "title", p.getTitle(),
                            "description", p.getDescription() == null ? "" : p.getDescription(),
                            "code", code,
                            "expiryDate", p.getExpiryDate() == null ? "" : p.getExpiryDate().toString(),
                            "businessName", p.getBusiness() != null ? p.getBusiness().getBusinessName() : "",
                            "businessId", p.getBusiness() != null ? p.getBusiness().getBusinessId() : 0L));
                });
        return out;
    }
}
