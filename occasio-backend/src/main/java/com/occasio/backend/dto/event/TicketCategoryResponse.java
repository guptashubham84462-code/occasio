package com.occasio.backend.dto.event;

import java.math.BigDecimal;

public record TicketCategoryResponse(
    long id, String name, BigDecimal price, int capacity, int seatsLeft) {}
