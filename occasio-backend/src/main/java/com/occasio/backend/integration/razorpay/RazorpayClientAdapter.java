package com.occasio.backend.integration.razorpay;

import static com.occasio.backend.exception.BusinessException.check;

import com.fasterxml.jackson.databind.JsonNode;
import com.occasio.backend.dto.payment.PaymentOrderResponse;
import com.occasio.backend.entity.Payment;
import com.occasio.backend.entity.Refund;
import com.occasio.backend.exception.PaymentException;
import java.time.Instant;
import java.util.Map;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

@Component
public class RazorpayClientAdapter {
  private final RestClient razorpay;

  public RazorpayClientAdapter(RestClient razorpay) {
    this.razorpay = razorpay;
  }

  @Value("${app.payments.enabled}")
  boolean enabled;

  private JsonNode request(String path, Map<String, Object> body, String key) {
    if (!enabled) throw new PaymentException("Checkout disabled");
    try {
      RestClient.RequestHeadersSpec<?> spec;
      if (body == null) spec = razorpay.get().uri(path);
      else {
        var post =
            razorpay
                .post()
                .uri(path)
                .contentType(org.springframework.http.MediaType.APPLICATION_JSON);
        if (key != null) post.header("X-Refund-Idempotency", key);
        spec = post.body(body);
      }
      var response = spec.retrieve().body(JsonNode.class);
      if (response == null) throw new PaymentException();
      return response;
    } catch (org.springframework.web.client.RestClientException ex) {
      throw new PaymentException();
    }
  }

  public PaymentOrderResponse create(long amount, String reference) {
    var link =
        request(
            "/payment_links",
            Map.of(
                "amount",
                amount,
                "currency",
                "INR",
                "accept_partial",
                false,
                "reference_id",
                reference,
                "expire_by",
                Instant.now().plusSeconds(1020).getEpochSecond()),
            null);
    String url = link.path("short_url").asText();
    String id = link.path("id").asText();
    if (!url.matches("https://rzp[.]io/[^ ]+") || !id.matches("plink_[a-zA-Z0-9]+"))
      throw new PaymentException();
    return new PaymentOrderResponse(id, url);
  }

  public JsonNode link(String id) {
    return request("/payment_links/" + id, null, null);
  }

  public JsonNode payment(String id) {
    check(id.matches("pay_[a-zA-Z0-9]+"), "Invalid payment");
    return request("/payments/" + id, null, null);
  }

  public JsonNode refund(Payment p, Refund r) {
    return r.gatewayRefundId == null
        ? request(
            "/payments/" + p.gatewayPaymentId + "/refund",
            Map.of("amount", r.amountPaise),
            r.idempotencyKey)
        : request("/refunds/" + r.gatewayRefundId, null, null);
  }
}
