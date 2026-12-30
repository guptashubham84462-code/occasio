package com.occasio.backend.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.client.RestClient;

@Configuration
public class RazorpayConfig {
  @Bean
  RestClient razorpay(
      @Value("${app.payments.enabled}") boolean enabled,
      @Value("${app.payments.razorpay.key-id}") String id,
      @Value("${app.payments.razorpay.key-secret}") String secret,
      @Value("${app.payments.razorpay.webhook-secret}") String webhook) {
    if (enabled && (id.isBlank() || secret.isBlank() || webhook.isBlank()))
      throw new IllegalStateException("Missing payment credentials");
    var factory = new org.springframework.http.client.SimpleClientHttpRequestFactory();
    factory.setConnectTimeout(4000);
    factory.setReadTimeout(8000);
    return RestClient.builder()
        .requestFactory(factory)
        .baseUrl("https://api.razorpay.com/v1")
        .defaultHeaders(h -> h.setBasicAuth(id, secret))
        .build();
  }
}
