package com.occasio.backend.dto.organizer;

import com.occasio.backend.enums.VerificationStatus;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record VerificationDecisionRequest(
    @NotNull VerificationStatus decision, @Size(max = 1000) String note) {}
