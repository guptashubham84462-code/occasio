package com.occasio.backend.dto.booking;

import com.occasio.backend.dto.event.EventResponse;
import com.occasio.backend.dto.ticket.TicketResponse;
import com.occasio.backend.enums.BookingStatus;
import java.math.BigDecimal;
import java.util.List;

public record BookingResponse(
    long id,
    EventResponse event,
    String participantName,
    int quantity,
    BigDecimal total,
    BookingStatus status,
    String code,
    boolean used,
    String qrImage,
    List<TicketResponse> tickets,
    String paymentUrl) {}
