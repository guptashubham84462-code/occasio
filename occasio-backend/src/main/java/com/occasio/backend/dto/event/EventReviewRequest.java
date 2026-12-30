package com.occasio.backend.dto.event;

import com.occasio.backend.enums.EventStatus;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record EventReviewRequest(@NotNull EventStatus decision, @Size(max = 1000) String note) {}
