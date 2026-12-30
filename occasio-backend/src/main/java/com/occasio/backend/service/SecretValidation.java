package com.occasio.backend.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

@Component
@org.springframework.context.annotation.Profile("!test")
public class SecretValidation {
  public SecretValidation(
      @Value("${app.security.jwt-secret-base64}") String jwt,
      @Value("${app.security.qr-encryption-key-base64}") String qr,
      @Value("${app.security.otp-pepper}") String pepper) {
    if (pepper.isBlank()
        || pepper.length() < 32
        || jwt.equals(qr)
        || jwt.equals(pepper)
        || qr.equals(pepper))
      throw new IllegalStateException("Provide three independent security keys");
  }
}
