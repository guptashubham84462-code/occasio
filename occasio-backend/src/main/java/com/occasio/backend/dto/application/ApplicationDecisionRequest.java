package com.occasio.backend.dto.application;

import com.occasio.backend.enums.ApplicationStatus;
import jakarta.validation.constraints.NotNull;

public record ApplicationDecisionRequest(@NotNull ApplicationStatus decision) {}
