package com.hackathon.bookingsystem.entity;

import jakarta.persistence.*;

import java.time.LocalDateTime;

/**
 * An action the AI agent decided to perform, e.g.
 * actionType = "CHECK_AVAILABILITY" | "CREATE_BOOKING" | "CANCEL_BOOKING" | "SUGGEST_PROMOTION"
 * parametersJson holds the extracted arguments (serviceId, date, time, ...).
 */
@Entity
public class AgentAction {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long actionId;

    @Column(nullable = false)
    private String actionType;

    @Column(length = 2000)
    private String parametersJson;

    private String status; // PENDING, EXECUTED, FAILED

    private LocalDateTime executedAt;

    @ManyToOne
    @JoinColumn(name = "chat_id", nullable = false)
    private ChatSession chatSession;

    public AgentAction() {
    }

    public AgentAction(ChatSession chatSession, String actionType, String parametersJson) {
        this.chatSession = chatSession;
        this.actionType = actionType;
        this.parametersJson = parametersJson;
        this.status = "PENDING";
    }

    public void markExecuted() {
        this.status = "EXECUTED";
        this.executedAt = LocalDateTime.now();
    }

    public void markFailed() {
        this.status = "FAILED";
        this.executedAt = LocalDateTime.now();
    }

    public Long getActionId() {
        return actionId;
    }

    public String getActionType() {
        return actionType;
    }

    public void setActionType(String actionType) {
        this.actionType = actionType;
    }

    public String getParametersJson() {
        return parametersJson;
    }

    public void setParametersJson(String parametersJson) {
        this.parametersJson = parametersJson;
    }

    public String getStatus() {
        return status;
    }

    public LocalDateTime getExecutedAt() {
        return executedAt;
    }

    public ChatSession getChatSession() {
        return chatSession;
    }
}
