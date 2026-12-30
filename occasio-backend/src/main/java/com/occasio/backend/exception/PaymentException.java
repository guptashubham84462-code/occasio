package com.occasio.backend.exception;


public class PaymentException extends BusinessException {
  public PaymentException() {
    this("Payment service unavailable");
  }

  public PaymentException(String message) {
    super(503, ErrorCode.UNAVAILABLE, message);
  }
}
