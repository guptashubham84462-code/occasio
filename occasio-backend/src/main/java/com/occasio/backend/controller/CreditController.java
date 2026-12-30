package com.occasio.backend.controller;

import com.occasio.backend.dto.credit.CreditBalanceResponse;
import com.occasio.backend.dto.credit.CreditLedgerResponse;
import com.occasio.backend.dto.credit.CreditPurchaseResponse;
import com.occasio.backend.service.CreditService;
import com.occasio.backend.service.PaymentService;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class CreditController {
  private final CreditService credits;
  private final PaymentService payments;

  public CreditController(CreditService credits, PaymentService payments) {
    this.credits = credits;
    this.payments = payments;
  }

  @GetMapping("/organizer/credits")
  public CreditBalanceResponse balance() {
    return credits.balance();
  }

  @GetMapping("/admin/credits")
  public List<CreditLedgerResponse> history() {
    return credits.history();
  }

  @PostMapping("/organizer/credits/purchases")
  public CreditPurchaseResponse purchase(
      @RequestHeader(value = "Idempotency-Key", required = false) String key) {
    return payments.purchase(key);
  }
}
