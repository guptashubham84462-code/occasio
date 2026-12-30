package com.occasio.backend.controller;

import com.occasio.backend.dto.payment.PaymentResponse;
import com.occasio.backend.dto.payment.PaymentVerificationRequest;
import com.occasio.backend.dto.payment.RefundResponse;
import com.occasio.backend.service.PaymentService;
import com.occasio.backend.service.RefundService;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class PaymentController {
  private final PaymentService service;
  private final RefundService refunds;

  public PaymentController(PaymentService service, RefundService refunds) {
    this.service = service;
    this.refunds = refunds;
  }

  @PostMapping("/payments/verify")
  public PaymentResponse verify(@Valid @RequestBody PaymentVerificationRequest r) {
    return service.verify(r.paymentId());
  }

  @GetMapping("/admin/refunds")
  public List<RefundResponse> refunds() {
    return refunds.list();
  }
}
