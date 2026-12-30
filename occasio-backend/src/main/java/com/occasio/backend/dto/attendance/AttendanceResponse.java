package com.occasio.backend.dto.attendance;

import com.occasio.backend.dto.event.EventResponse;
import com.occasio.backend.enums.AttendanceStatus;
import java.time.Instant;

public record AttendanceResponse(
    long applicationId,
    EventResponse event,
    String participantName,
    String code,
    AttendanceStatus status,
    Instant checkInAt,
    Instant checkOutAt,
    String qrImage) {}
