package com.occasio.backend.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
@io.swagger.v3.oas.annotations.security.SecurityScheme(
    name = "bearer",
    type = io.swagger.v3.oas.annotations.enums.SecuritySchemeType.HTTP,
    scheme = "bearer",
    bearerFormat = "JWT")
public class OpenApiConfig {
  @Bean
  io.swagger.v3.oas.models.OpenAPI api() {
    return new io.swagger.v3.oas.models.OpenAPI()
        .info(new io.swagger.v3.oas.models.info.Info().title("Occasio").version("1"))
        .addSecurityItem(
            new io.swagger.v3.oas.models.security.SecurityRequirement().addList("bearer"));
  }
}
