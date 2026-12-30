package com.occasio.backend.dto.attendance;

import java.time.Instant;

public record ScanLogResponse(Instant time, String text) {}
