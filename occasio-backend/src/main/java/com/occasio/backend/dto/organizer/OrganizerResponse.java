package com.occasio.backend.dto.organizer;

import com.occasio.backend.enums.VerificationStatus;

public record OrganizerResponse(
    long id, String name, String contact, VerificationStatus status, String note) {}
