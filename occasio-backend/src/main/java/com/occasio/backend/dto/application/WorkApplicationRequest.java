package com.occasio.backend.dto.application;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

public record WorkApplicationRequest(
    @Positive long eventId, @NotBlank @Size(max = 1500) String skills) {}
