package com.occasio.backend.dto.credit;

import com.occasio.backend.enums.PaymentStatus;

public record CreditPurchaseResponse(long id, String paymentUrl, PaymentStatus status) {}
