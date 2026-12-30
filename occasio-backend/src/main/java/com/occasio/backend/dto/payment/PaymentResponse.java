package com.occasio.backend.dto.payment;

import com.occasio.backend.enums.PaymentStatus;
import java.math.BigDecimal;

public record PaymentResponse(
    long id, PaymentStatus status, BigDecimal amount, String paymentUrl) {}
