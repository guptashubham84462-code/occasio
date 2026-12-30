package com.occasio.backend.dto.notification;

import java.time.Instant;

public record NotificationResponse(long id, String text, boolean read, Instant createdAt) {}
