package com.demo.dto;

import java.time.Instant;

public record NotificationMessage(
        String from,
        String message,
        Instant timestamp
) {
    public NotificationMessage(String from, String message) {
        this(from, message, Instant.now());
    }
}
