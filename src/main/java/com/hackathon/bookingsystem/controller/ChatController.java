package com.hackathon.bookingsystem.controller;

import com.hackathon.bookingsystem.service.AiAgentService;
import com.hackathon.bookingsystem.exception.AiServiceUnavailableException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/chat")
public class ChatController {

    private final AiAgentService aiAgentService;

    public ChatController(AiAgentService aiAgentService) {
        this.aiAgentService = aiAgentService;
    }

    public record ChatRequest(Long userId, Long chatId, String message) {
    }

    /** The AI-agent endpoint: user sends a message, agent decides and performs actions. */
    @PostMapping
    public ResponseEntity<Map<String, String>> chat(@RequestBody ChatRequest req) {
        String reply = aiAgentService.handleChat(req.userId(), req.chatId(), req.message());
        return ResponseEntity.ok(Map.of("reply", reply));
    }

    @ExceptionHandler(AiServiceUnavailableException.class)
    public ResponseEntity<Map<String, String>> handleAiUnavailable(AiServiceUnavailableException e) {
        return ResponseEntity.status(HttpStatus.BAD_GATEWAY).body(Map.of("error", e.getMessage()));
    }
}
