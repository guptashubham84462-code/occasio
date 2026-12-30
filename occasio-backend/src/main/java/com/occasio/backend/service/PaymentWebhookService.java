package com.occasio.backend.service;

import static com.occasio.backend.exception.BusinessException.check;
import static com.occasio.backend.exception.BusinessException.state;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.occasio.backend.entity.PaymentWebhookEvent;
import com.occasio.backend.exception.ResourceNotFoundException;
import com.occasio.backend.integration.razorpay.RazorpaySignatureVerifier;
import com.occasio.backend.repository.PaymentRepository;
import com.occasio.backend.repository.PaymentWebhookEventRepository;
import com.occasio.backend.util.SecureTokenGenerator;
import java.time.Instant;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class PaymentWebhookService {
  private final RazorpaySignatureVerifier verifier;
  private final ObjectMapper json;
  private final PaymentWebhookEventRepository events;
  private final PaymentRepository payments;
  private final PaymentService service;

  public PaymentWebhookService(
      RazorpaySignatureVerifier verifier,
      ObjectMapper json,
      PaymentWebhookEventRepository events,
      PaymentRepository payments,
      PaymentService service) {
    this.verifier = verifier;
    this.json = json;
    this.events = events;
    this.payments = payments;
    this.service = service;
  }

  public void accept(byte[] body, String signature, String event) {
    verifier.verify(body, signature);
    JsonNode data;
    try {
      data = json.readTree(body);
    } catch (java.io.IOException ex) {
      throw new IllegalArgumentException();
    }
    String type = data.required("event").asText();
    if (!type.startsWith("payment_link.")) return;
    String link = data.at("/payload/payment_link/entity/id").asText();
    var p = payments.findByGatewayOrderId(link).orElseThrow(ResourceNotFoundException::new);
    check(!event.isBlank() && event.length() <= 160, "Invalid event");
    String hash = SecureTokenGenerator.hash(body);
    var existing = events.findAllByProviderEventId(event);
    if (!existing.isEmpty()) {
      state(existing.getFirst().payloadSha256.equals(hash), "Webhook mismatch");
      return;
    }
    service.reconcile(p.id);
    var log = new PaymentWebhookEvent();
    log.providerEventId = event;
    log.eventType = type;
    log.payloadSha256 = hash;
    log.processingStatus = "PROCESSED";
    log.processedAt = Instant.now();
    log.attemptCount = 1;
    events.save(log);
  }
}
