package com.hackathon.bookingsystem.service;

import com.hackathon.bookingsystem.entity.AgentAction;
import com.hackathon.bookingsystem.entity.ChatSession;
import com.hackathon.bookingsystem.entity.User;
import com.hackathon.bookingsystem.repository.AgentActionRepository;
import com.hackathon.bookingsystem.repository.ChatSessionRepository;
import com.hackathon.bookingsystem.repository.UserRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;

/**
 * AI agent service: the "YTL-bank-style" built-in assistant.
 *
 * Flow: user message -> LLM (ilmu-glm-5.3) decides an action -> we execute it
 * against BookingService -> reply to the user.
 *
 * TODO (teammate 4): implement callLlm() body with the real request format of
 * the hackathon-provided endpoint, and extend executeAction() with more tools.
 */
@Service
public class AiAgentService {

    private final BookingService bookingService;
    private final ChatSessionRepository chatSessionRepository;
    private final AgentActionRepository agentActionRepository;
    private final UserRepository userRepository;

    @Value("${app.ai.base-url}")
    private String baseUrl;

    @Value("${app.ai.api-key}")
    private String apiKey;

    @Value("${app.ai.model}")
    private String model;

    private final HttpClient http = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(10))
            .build();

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

        // 1. Ask the LLM what to do (returns JSON: {"action": "...", "parameters": {...}} or {"reply": "..."})
        String llmDecision = callLlm(userMessage);

        // 2. Execute the decided action and record it
        AgentAction action = new AgentAction(session, extractActionType(llmDecision), llmDecision);
        String reply;
        try {
            reply = executeAction(extractActionType(llmDecision), llmDecision, userMessage);
            action.markExecuted();
        } catch (Exception e) {
            action.markFailed();
            reply = "Sorry, I couldn't do that: " + e.getMessage();
        }
        agentActionRepository.save(action);
        return reply;
    }

    /** Minimal tool dispatcher — extend with more actions as the demo grows. */
    private String executeAction(String actionType, String decisionJson, String fallbackMessage) {
        return switch (actionType) {
            case "REPLY" -> extractReply(decisionJson, fallbackMessage);
            // TODO: case "CHECK_AVAILABILITY" -> ...
            // TODO: case "CREATE_BOOKING" -> bookingService.createBooking(...)
            // TODO: case "CANCEL_BOOKING" -> bookingService.cancelBooking(...)
            default -> extractReply(decisionJson, fallbackMessage);
        };
    }

    private String extractActionType(String llmJson) {
        // TODO: parse properly with Jackson once callLlm() is real
        if (llmJson == null) return "REPLY";
        if (llmJson.contains("CREATE_BOOKING")) return "CREATE_BOOKING";
        if (llmJson.contains("CANCEL_BOOKING")) return "CANCEL_BOOKING";
        if (llmJson.contains("CHECK_AVAILABILITY")) return "CHECK_AVAILABILITY";
        return "REPLY";
    }

    private String extractReply(String llmJson, String fallback) {
        // TODO: parse properly with Jackson once callLlm() is real
        return fallback;
    }

    /**
     * TODO (teammate 4): POST the conversation + tool descriptions to the LLM API
     * and return its decision JSON. Skeleton shown below.
     */
    private String callLlm(String userMessage) {
        // String requestBody = """
        //     {
        //       "model": "%s",
        //       "messages": [
        //         {"role": "system", "content": "You are a booking assistant. Decide an action: CHECK_AVAILABILITY, CREATE_BOOKING, CANCEL_BOOKING, or REPLY. Respond as JSON {\"action\": ..., \"parameters\": {...}}."},
        //         {"role": "user", "content": "%s"}
        //       ]
        //     }
        // """.formatted(model, userMessage.replace("\"", "'"));
        //
        // HttpRequest request = HttpRequest.newBuilder()
        //         .uri(URI.create(baseUrl + "/chat/completions"))
        //         .header("Authorization", "Bearer " + apiKey)
        //         .header("Content-Type", "application/json")
        //         .POST(HttpRequest.BodyPublishers.ofString(requestBody))
        //         .build();
        // HttpResponse<String> response = http.send(request, HttpResponse.BodyHandlers.ofString());
        // return response.body();
        return "{\"action\": \"REPLY\"}"; // placeholder until wired to the real API
    }
}
