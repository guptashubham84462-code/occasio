package com.occasio.backend.service;

import static org.junit.jupiter.api.Assertions.*;

import com.occasio.backend.dto.auth.RegisterRequest;
import com.occasio.backend.enums.Role;
import com.occasio.backend.exception.BusinessException;
import com.occasio.backend.security.RateLimitFilter;
import org.junit.jupiter.api.Test;

public class AuthServiceTest {
  @Test
  void refusesAdminRegistration() {
    var auth = new AuthService(null, null, null, null, null, null);
    assertThrows(
        BusinessException.class,
        () ->
            auth.register(
                new RegisterRequest(
                    "Admin", "admin@example.org", "1234567890", "password", Role.ADMIN)));
  }

  @Test
  void limitsPerKey() {
    var filter = new RateLimitFilter();
    assertTrue(filter.allowed("a", 1));
    assertFalse(filter.allowed("a", 1));
    assertTrue(filter.allowed("b", 1));
  }
}
