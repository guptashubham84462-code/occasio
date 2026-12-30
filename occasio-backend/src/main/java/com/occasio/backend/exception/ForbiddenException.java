package com.occasio.backend.exception;


public class ForbiddenException extends BusinessException {
  public ForbiddenException() {
    this("Access denied");
  }

  public ForbiddenException(String message) {
    super(403, ErrorCode.FORBIDDEN, message);
  }
}
