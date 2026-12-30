package com.occasio.backend.dto.event;

import com.occasio.backend.enums.EventStatus;
import com.occasio.backend.enums.EventType;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

public record EventResponse(
    long id,
    EventType type,
    String title,
    String category,
    LocalDate date,
    LocalTime time,
    String venue,
    String city,
    BigDecimal price,
    int capacity,
    int booked,
    int seatsLeft,
    BigDecimal hours,
    EventStatus status,
    String note,
    String description,
    String imageUrl,
    String organizerName,
    List<TicketCategoryResponse> ticketCategories) {}
