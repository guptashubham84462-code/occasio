package com.occasio.backend.dto.application;

import com.occasio.backend.dto.event.EventResponse;
import com.occasio.backend.enums.ApplicationStatus;
import java.time.LocalDate;

public record WorkApplicationResponse(
    long id,
    EventResponse event,
    String participantName,
    String skills,
    ApplicationStatus status,
    LocalDate appliedOn,
    String phone) {}
