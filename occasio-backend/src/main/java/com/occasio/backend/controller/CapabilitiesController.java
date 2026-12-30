package com.occasio.backend.controller;

import java.util.Map;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class CapabilitiesController {
  @GetMapping("/capabilities")
  public Map<String, Boolean> capabilities(@Value("${app.payments.enabled}") boolean payments) {
    return Map.of("payments", payments);
  }
}
