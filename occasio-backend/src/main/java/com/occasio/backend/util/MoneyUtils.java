package com.occasio.backend.util;

import java.math.BigDecimal;

public final class MoneyUtils {
  private MoneyUtils() {}

  public static long paise(BigDecimal amount) {
    return amount.movePointRight(2).longValueExact();
  }

  public static BigDecimal rupees(long amount) {
    return BigDecimal.valueOf(amount, 2);
  }
}
