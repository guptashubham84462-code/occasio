package com.occasio.backend.dto.dispute;

import com.occasio.backend.dto.event.EventResponse;
import com.occasio.backend.enums.AttendanceStatus;
import com.occasio.backend.enums.DisputeStatus;

public record DisputeResponse(
    long id,
    long applicationId,
    EventResponse event,
    String participantName,
    String text,
    DisputeStatus status,
    String resolution,
    AttendanceStatus attendanceStatus,
    String paymentReference) {}
