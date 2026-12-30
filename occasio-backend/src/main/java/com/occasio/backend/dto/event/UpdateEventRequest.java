package com.occasio.backend.dto.event;

import com.occasio.backend.enums.EventType;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

public record UpdateEventRequest(
    @NotNull EventType type,
    @NotBlank @Size(max = 200) String title,
    @Size(max = 80) String category,
    @NotNull LocalDate date,
    @NotNull LocalTime time,
    @DecimalMin("0.01") @DecimalMax("24") @Digits(integer = 2, fraction = 2) BigDecimal hours,
    @NotBlank @Size(max = 255) String venue,
    @NotBlank @Size(max = 100) String city,
    @Positive @Max(1000000) int capacity,
    @NotNull @PositiveOrZero @Digits(integer = 10, fraction = 2) BigDecimal price,
    @NotBlank @Size(max = 10000) String description,
    @Size(max = 2048) @Pattern(regexp = "https://[^\\s]+|") String imageUrl,
    @Size(max = 100) List<@NotNull @Valid TicketCategoryRequest> ticketCategories) {
  public CreateEventRequest create() {
    return new CreateEventRequest(
        type,
        title,
        category,
        date,
        time,
        hours,
        venue,
        city,
        capacity,
        price,
        description,
        imageUrl,
        ticketCategories);
  }
}
