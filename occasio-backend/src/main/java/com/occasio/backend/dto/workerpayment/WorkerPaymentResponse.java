package com.occasio.backend.dto.workerpayment;

import com.occasio.backend.dto.event.EventResponse;
import com.occasio.backend.enums.WorkerPaymentStatus;
import java.math.BigDecimal;

public record WorkerPaymentResponse(
    long applicationId,
    EventResponse event,
    String participantName,
    String organizerName,
    BigDecimal amount,
    WorkerPaymentStatus status,
    String reference,
    String payTo,
    boolean checkedOut) {}
