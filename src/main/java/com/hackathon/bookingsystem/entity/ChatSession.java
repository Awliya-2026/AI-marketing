package com.hackathon.bookingsystem.entity;

import jakarta.persistence.*;

import java.time.LocalDateTime;

/** One AI-agent conversation with a user. */
@Entity
public class ChatSession {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long chatId;

    @Column(nullable = false)
    private LocalDateTime createdAt;

    @ManyToOne
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    public ChatSession() {
    }

    public ChatSession(User user) {
        this.user = user;
        this.createdAt = LocalDateTime.now();
    }

    public Long getChatId() {
        return chatId;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public User getUser() {
        return user;
    }

    public void setUser(User user) {
        this.user = user;
    }
}
