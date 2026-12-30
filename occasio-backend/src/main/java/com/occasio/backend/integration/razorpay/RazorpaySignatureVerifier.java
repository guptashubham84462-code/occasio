package com.occasio.backend.integration.razorpay;

import static com.occasio.backend.exception.BusinessException.allow;

import com.occasio.backend.util.SecureTokenGenerator;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

@Component
public class RazorpaySignatureVerifier {
  public RazorpaySignatureVerifier() {}

  @Value("${app.payments.razorpay.webhook-secret}")
  String secret;

  @Value("${app.payments.enabled}")
  boolean enabled;

  public void verify(byte[] body, String signature) {
    allow(
        enabled
            && !secret.isBlank()
            && SecureTokenGenerator.equal(SecureTokenGenerator.mac(secret, body), signature));
  }
}
