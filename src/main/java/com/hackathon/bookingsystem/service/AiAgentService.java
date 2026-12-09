package com.hackathon.bookingsystem.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.hackathon.bookingsystem.entity.AgentAction;
import com.hackathon.bookingsystem.entity.Appointment;
import com.hackathon.bookingsystem.entity.ChatSession;
import com.hackathon.bookingsystem.entity.User;
import com.hackathon.bookingsystem.exception.AiServiceUnavailableException;
import com.hackathon.bookingsystem.repository.AgentActionRepository;
import com.hackathon.bookingsystem.repository.ChatSessionRepository;
import com.hackathon.bookingsystem.repository.UserRepository;
import org.springframework.beans.factory.annotation.Value;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

/**
 * AI agent service: the "YTL-bank-style" built-in assistant.
 *
 * Flow: user message -> LLM (ilmu-glm-5.3) decides an action -> we execute it
 * against BookingService -> reply to the user. Every decision is stored as an
 * AgentAction for auditability.
 */
@Service
public class AiAgentService {

    private static final Logger log = LoggerFactory.getLogger(AiAgentService.class);
    private final BookingService bookingService;
    private final ChatSessionRepository chatSessionRepository;
    private final AgentActionRepository agentActionRepository;
    private final UserRepository userRepository;
    private final ObjectMapper json = new ObjectMapper();

    @Value("${app.ai.base-url}")
    private String baseUrl;

    @Value("${app.ai.api-key}")
    private String apiKey;

    @Value("${app.ai.model}")
    private String model;

    private final HttpClient http = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(15))
            .build();

    private static final String SYSTEM_PROMPT = """
            You are BookFlow's in-app booking assistant. Today's date is %s.

            The user is customer #%d. Available services: %s

            Decide ONE action and respond with ONLY a JSON object, no markdown, no extra text:
            {"action": "CHECK_AVAILABILITY", "serviceId": <id>, "date": "YYYY-MM-DD"}
            {"action": "CREATE_BOOKING", "serviceId": <id>, "date": "YYYY-MM-DD", "time": "HH:MM"}
            {"action": "CANCEL_BOOKING", "appointmentId": <id>}
            {"action": "REPLY", "message": "<conversational answer>"}

            Rules:
            - Resolve vague dates ("tomorrow", "next Monday") into YYYY-MM-DD and times like "2pm" into "14:00".
            - CREATE_BOOKING only when service, date AND time are all known; otherwise REPLY asking for the missing detail.
            - serviceId must come from the available services list above, matched by name.
            - appointmentId for cancellation only if the user names an existing booking number; otherwise REPLY asking which booking.
            """;

    public AiAgentService(BookingService bookingService,
                          ChatSessionRepository chatSessionRepository,
                          AgentActionRepository agentActionRepository,
                          UserRepository userRepository) {
        this.bookingService = bookingService;
        this.chatSessionRepository = chatSessionRepository;
        this.agentActionRepository = agentActionRepository;
        this.userRepository = userRepository;
    }

    public String handleChat(Long userId, Long chatId, String userMessage) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new IllegalArgumentException("User not found"));

        ChatSession session = (chatId != null)
                ? chatSessionRepository.findById(chatId).orElseGet(() -> new ChatSession(user))
                : new ChatSession(user);
        session = chatSessionRepository.save(session);

        // Owners don't book — route them to the marketing/business helper instead
        if (user instanceof com.hackathon.bookingsystem.entity.BusinessOwner) {
            return marketingHelper(userMessage, userId);
        }

        // Staff don't book either — their assistant answers "who are my customers / what slots on <date>?"
        if (user instanceof com.hackathon.bookingsystem.entity.StaffAccount) {
            return staffScheduleHelper(userMessage, userId);
        }

        String decision = callLlm(user.getUserId(), userMessage);
        String actionType = extractField(decision, "action");
        if (actionType == null) actionType = "REPLY";

        AgentAction action = new AgentAction(session, actionType, decision);
        String reply;
        try {
            reply = executeAction(decision, actionType, userMessage, user.getUserId());
            action.markExecuted();
        } catch (Exception e) {
            action.markFailed();
            reply = "Sorry, I couldn't do that: " + e.getMessage();
        }
        agentActionRepository.save(action);
        return reply;
    }

    /**
     * Business-owner AI helper: business growth advisor instead of booking assistant.
     * Suggests promos, pricing ideas, no-show reduction, etc.
     */
    private String marketingHelper(String ownerMessage, Long ownerId) {
        String system = """
                You are BookFlow's business assistant for a business owner (user #%d).
                They do NOT book appointments — you advise on growing their business:
                promotion ideas, pricing suggestions, reducing no-shows, filling quiet slots,
                improving customer reviews. Keep answers practical and under 120 words.
                If they ask to book something, remind them customers do the bookings and
                redirect to business advice.
                """.formatted(ownerId);
        try {
            String body = json.writeValueAsString(java.util.Map.of(
                    "model", model,
                    "messages", List.of(
                            java.util.Map.of("role", "system", "content", system),
                            java.util.Map.of("role", "user", "content", ownerMessage)),
                    "temperature", 0.6));
            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(baseUrl + "/chat/completions"))
                    .header("Authorization", "Bearer " + apiKey)
                    .header("Content-Type", "application/json")
                    .timeout(Duration.ofSeconds(45))
                    .POST(HttpRequest.BodyPublishers.ofString(body))
                    .build();
            HttpResponse<String> response = http.send(request, HttpResponse.BodyHandlers.ofString());
            JsonNode root = json.readTree(response.body());
            return root.path("choices").path(0).path("message").path("content").asText();
        } catch (Exception e) {
            return "Business assistant unavailable: " + e.getMessage();
        }
    }

    /**
     * Staff schedule assistant: looks up the real day schedule first (no LLM needed for data),
     * then lets the LLM phrase the answer. Understands a date in the message
     * (e.g. "who do I see on 2026-12-15?" / "my slots tomorrow").
     */
    private String staffScheduleHelper(String staffMessage, Long userId) {
        // resolve the staff profile
        com.hackathon.bookingsystem.entity.StaffAccount sa =
                (com.hackathon.bookingsystem.entity.StaffAccount) userRepository.findById(userId).orElse(null);
        if (sa == null || sa.getStaff() == null) return "You are not linked to a staff profile.";

        // find a date in the message (yyyy-MM-dd), else fall back to tomorrow
        java.time.LocalDate date = java.time.LocalDate.now().plusDays(1);
        java.util.regex.Matcher dm = java.util.regex.Pattern
                .compile("\\d{4}-\\d{2}-\\d{2}").matcher(staffMessage);
        if (dm.find()) {
            try { date = java.time.LocalDate.parse(dm.group()); } catch (Exception ignored) { }
        }

        // fetch the real schedule for that day from the database
        String schedule;
        try {
            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create("http://localhost:8080/api/staff/day/" + userId + "?date=" + date))
                    .timeout(Duration.ofSeconds(10))
                    .GET().build();
            HttpResponse<String> response = http.send(request, HttpResponse.BodyHandlers.ofString());
            schedule = response.body();
        } catch (Exception e) {
            schedule = "[]";
        }

        String system = """
                You are TapBook's schedule assistant for a staff member (user #%d).
                Below is their REAL appointment list for %s, as JSON (empty array = day off, nothing booked).
                Answer questions about that day: who their customers are, at what times, which services,
                each appointment's status. Be friendly and under 120 words. List appointments in time order.
                If the list is empty, say the day is clear.
                If they ask about a different date, tell them to include the date as yyyy-MM-dd.
                DATA: %s
                """.formatted(userId, date, schedule);

        try {
            String body = json.writeValueAsString(java.util.Map.of(
                    "model", model,
                    "messages", List.of(
                            java.util.Map.of("role", "system", "content", system),
                            java.util.Map.of("role", "user", "content", staffMessage)),
                    "temperature", 0.4));
            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(baseUrl + "/chat/completions"))
                    .header("Authorization", "Bearer " + apiKey)
                    .header("Content-Type", "application/json")
                    .timeout(Duration.ofSeconds(45))
                    .POST(HttpRequest.BodyPublishers.ofString(body))
                    .build();
            HttpResponse<String> response = http.send(request, HttpResponse.BodyHandlers.ofString());
            JsonNode root = json.readTree(response.body());
            return root.path("choices").path(0).path("message").path("content").asText();
        } catch (Exception e) {
            // fallback: raw schedule without LLM polish
            return "Schedule for " + date + ": " + (schedule.equals("[]") ? "nothing booked — clear day." : schedule);
        }
    }

    private String executeAction(String decision, String actionType, String userMessage, Long userId) {
        switch (actionType) {
            case "CREATE_BOOKING": {
                Long serviceId = Long.valueOf(extractField(decision, "serviceId"));
                LocalDate date = LocalDate.parse(extractField(decision, "date"));
                LocalTime time = LocalTime.parse(normalizeTime(extractField(decision, "time")));
                Appointment a = bookingService.createBooking(userId, serviceId, date, time);
                return String.format("Done! Booked %s on %s at %s. Confirmation #%d.",
                        a.getService().getServiceName(), date, time, a.getAppointmentId());
            }
            case "CHECK_AVAILABILITY": {
                Long serviceId = Long.valueOf(extractField(decision, "serviceId"));
                LocalDate date = LocalDate.parse(extractField(decision, "date"));
                return "Service #" + serviceId + " on " + date + " — I can check specific times: just say e.g. \"book it at 2pm\".";
            }
            case "CANCEL_BOOKING": {
                Long appointmentId = Long.valueOf(extractField(decision, "appointmentId"));
                double fee = bookingService.cancelBooking(appointmentId);
                return String.format("Booking #%d cancelled. Cancellation fee: RM %.2f.", appointmentId, fee);
            }
            default: {
                String msg = extractField(decision, "message");
                return msg != null ? msg : userMessage;
            }
        }
    }

    /** Calls the ilmu LLM (OpenAI-compatible chat/completions) and returns its JSON decision. */
    private String callLlm(Long userId, String userMessage) {
        if (apiKey == null || apiKey.isBlank() || "PASTE_TOKEN_HERE".equals(apiKey)) {
            throw new AiServiceUnavailableException(
                    "AI assistant is not configured. Set app.ai.api-key in application-local.yml.");
        }
        try {
            String system = SYSTEM_PROMPT.formatted(LocalDate.now(), userId, serviceCatalogue());
            String body = json.writeValueAsString(java.util.Map.of(
                    "model", model,
                    "messages", List.of(
                            java.util.Map.of("role", "system", "content", system),
                            java.util.Map.of("role", "user", "content", userMessage)),
                    "temperature", 0.1));

            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(baseUrl + "/chat/completions"))
                    .header("Authorization", "Bearer " + apiKey)
                    .header("Content-Type", "application/json")
                    .timeout(Duration.ofSeconds(45))
                    .POST(HttpRequest.BodyPublishers.ofString(body))
                    .build();

            HttpResponse<String> response = http.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() != 200) {
                throw new IllegalStateException("LLM API returned " + response.statusCode());
            }
            JsonNode root = json.readTree(response.body());
            String content = root.path("choices").path(0).path("message").path("content").asText();
            return stripToJsonObject(content);
        } catch (Exception e) {
            log.error("AI completion request failed", e);
            throw new AiServiceUnavailableException(
                    "AI assistant is temporarily unavailable. Please try again later.", e);
        }
    }

    private String serviceCatalogue() {
        StringBuilder sb = new StringBuilder();
        bookingService.listAllServices().forEach(s ->
                sb.append(String.format("[id=%d] %s (%s, RM%.2f). ", s.getServiceId(), s.getServiceName(),
                        s.getClass().getSimpleName(), s.getPrice())));
        return sb.toString();
    }

    private String extractField(String decisionJson, String field) {
        try {
            JsonNode node = json.readTree(decisionJson);
            JsonNode value = node.path(field);
            return value.isMissingNode() ? null : value.asText();
        } catch (Exception e) {
            return null;
        }
    }

    private String normalizeTime(String t) {
        if (t == null) return "09:00";
        return t.contains(":") ? t : t + ":00";
    }

    /** Strips markdown fences / prose so only the JSON object remains. */
    private String stripToJsonObject(String content) {
        if (content == null) return "{}";
        String c = content.trim();
        int start = c.indexOf('{');
        int end = c.lastIndexOf('}');
        return (start >= 0 && end > start) ? c.substring(start, end + 1) : "{}";
    }
}
