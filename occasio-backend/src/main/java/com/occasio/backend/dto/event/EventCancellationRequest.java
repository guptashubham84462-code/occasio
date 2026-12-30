package com.occasio.backend.dto.event;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record EventCancellationRequest(@NotBlank @Size(max = 500) String reason) {}
