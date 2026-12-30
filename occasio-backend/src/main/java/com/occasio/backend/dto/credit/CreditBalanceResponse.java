package com.occasio.backend.dto.credit;

import java.util.List;

public record CreditBalanceResponse(long balance, List<CreditLedgerResponse> ledger) {}
