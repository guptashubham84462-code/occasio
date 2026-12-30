package com.occasio.backend.dto.payment;

import com.occasio.backend.enums.RefundStatus;
import java.math.BigDecimal;

public record RefundResponse(long id, RefundStatus status, BigDecimal amount) {}
