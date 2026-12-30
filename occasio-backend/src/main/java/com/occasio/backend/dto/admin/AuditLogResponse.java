package com.occasio.backend.dto.admin;

import java.time.Instant;

public record AuditLogResponse(Instant time, String text) {}
