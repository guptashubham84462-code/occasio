package com.occasio.backend.dto.payment;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

public record RefundRequest(@Positive long paymentId, @NotBlank @Size(max = 500) String reason) {}
