package com.occasio.backend.dto.workerpayment;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record MarkPaymentPaidRequest(@NotBlank @Size(max = 160) String reference) {}
