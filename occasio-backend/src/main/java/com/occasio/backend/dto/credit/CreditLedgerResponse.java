package com.occasio.backend.dto.credit;

import java.time.LocalDate;

public record CreditLedgerResponse(
    String organizerName, LocalDate date, String description, int change) {}
