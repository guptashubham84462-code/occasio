package com.occasio.backend.service;

import static org.junit.jupiter.api.Assertions.*;

import com.occasio.backend.exception.BusinessException;
import com.occasio.backend.util.MoneyUtils;
import java.math.BigDecimal;
import org.junit.jupiter.api.Test;

public class PaymentServiceTest {
  @Test
  void exactPaise() {
    assertEquals(1234L, MoneyUtils.paise(new BigDecimal("12.34")));
    assertThrows(ArithmeticException.class, () -> MoneyUtils.paise(new BigDecimal("0.001")));
  }

  @Test
  void idempotencyKeys() {
    assertEquals("abc-123", PaymentService.key("abc-123"));
    assertNotEquals(PaymentService.key(null), PaymentService.key(null));
    assertThrows(BusinessException.class, () -> PaymentService.key(""));
  }
}
