package com.occasio.backend.dto.organizer;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import java.util.List;

public record VerificationRequest(@NotEmpty @Size(max = 5) List<@NotNull @Positive Long> fileIds) {}
