package com.occasio.backend.dto.booking;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Positive;

public record BookingRequest(
    @Positive long eventId, @Min(1) @Max(6) int quantity, @Positive Long ticketCategoryId) {}
