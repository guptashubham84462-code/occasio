package com.occasio.backend.dto.ticket;

import com.occasio.backend.enums.TicketStatus;

public record TicketResponse(
    long id, TicketStatus status, boolean used, String code, String qrImage) {}
