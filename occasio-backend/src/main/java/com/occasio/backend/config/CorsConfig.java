package com.occasio.backend.config;

import java.util.List;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

@Configuration
public class CorsConfig {
  @Bean
  UrlBasedCorsConfigurationSource corsConfigurationSource(
      @Value("${app.cors.allowed-origins}") List<String> origins) {
    for (String origin : origins) {
      var uri = java.net.URI.create(origin);
      if (uri.getHost() == null
          || uri.getUserInfo() != null
          || !List.of("https", "http").contains(uri.getScheme())
          || uri.getQuery() != null
          || uri.getFragment() != null
          || !uri.getPath().isEmpty()) throw new IllegalStateException("Invalid CORS origin");
    }
    var c = new CorsConfiguration();
    c.setAllowedOrigins(origins);
    c.setAllowedHeaders(List.of("Authorization", "Content-Type", "Accept", "Idempotency-Key"));
    c.setAllowedMethods(List.of("GET", "PUT", "POST", "DELETE", "OPTIONS", "PATCH"));
    c.setAllowCredentials(true);
    c.validateAllowCredentials();
    var source = new UrlBasedCorsConfigurationSource();
    source.registerCorsConfiguration("/**", c);
    return source;
  }
}
