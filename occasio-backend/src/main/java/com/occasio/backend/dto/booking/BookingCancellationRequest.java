package com.occasio.backend.dto.booking;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record BookingCancellationRequest(@NotBlank @Size(max = 500) String reason) {}
