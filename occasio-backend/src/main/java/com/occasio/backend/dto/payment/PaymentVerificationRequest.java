package com.occasio.backend.dto.payment;

import jakarta.validation.constraints.Positive;

public record PaymentVerificationRequest(@Positive long paymentId) {}
