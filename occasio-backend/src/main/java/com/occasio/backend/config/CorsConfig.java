package com.occasio.backend.config;

import java.net.URI;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Stream;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

@Configuration
public class CorsConfig {
  @Bean
  UrlBasedCorsConfigurationSource corsConfigurationSource(
      @Value("${app.cors.allowed-origins}") String allowedOrigins,
      @Value("${app.frontend-url}") String frontendUrl) {
    var origins = Stream.concat(Stream.of(frontendUrl), Arrays.stream(allowedOrigins.split(",")))
        .map(String::strip)
        .filter(value -> !value.isEmpty())
        .map(CorsConfig::origin)
        .distinct()
        .toList();
    if (origins.isEmpty()) throw new IllegalStateException("No trusted CORS origins configured");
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

  private static String origin(String value) {
    URI uri = URI.create(value);
    if (uri.getHost() == null
        || uri.getRawUserInfo() != null
        || !List.of("https", "http").contains(uri.getScheme())
        || uri.getPort() > 65535
        || uri.getRawQuery() != null
        || uri.getRawFragment() != null
        || !List.of("", "/").contains(uri.getRawPath())) {
      throw new IllegalStateException("Invalid CORS origin");
    }
    return uri.getScheme() + "://" + uri.getRawAuthority();
  }
}
