package com.occasio.backend.controller;

import com.occasio.backend.service.PaymentWebhookService;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class PaymentWebhookController {
  private final PaymentWebhookService service;

  public PaymentWebhookController(PaymentWebhookService service) {
    this.service = service;
  }

  @PostMapping("/payments/webhook")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  public void webhook(
      @RequestBody byte[] body,
      @RequestHeader("X-Razorpay-Signature") String signature,
      @RequestHeader("X-Razorpay-Event-Id") String event) {
    service.accept(body, signature, event);
  }
}
