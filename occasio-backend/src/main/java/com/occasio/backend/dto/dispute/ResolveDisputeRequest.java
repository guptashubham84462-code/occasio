package com.occasio.backend.dto.dispute;

import com.occasio.backend.enums.WorkerPaymentStatus;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record ResolveDisputeRequest(
    @NotNull WorkerPaymentStatus outcome, @NotBlank @Size(max = 5000) String note) {}
