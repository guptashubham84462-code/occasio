package com.occasio.backend.exception;


public class BusinessException extends RuntimeException {
  public final int status;
  public final ErrorCode code;

  public BusinessException(int status, ErrorCode code, String message) {
    super(message);
    this.status = status;
    this.code = code;
  }

  public static void check(boolean valid, String message) {
    if (!valid) throw new BusinessException(400, ErrorCode.INVALID_INPUT, message);
  }

  public static void state(boolean valid, String message) {
    if (!valid) throw new ConflictException(message);
  }

  public static void allow(boolean valid) {
    if (!valid) throw new ForbiddenException();
  }

  public static BusinessException unauthorized() {
    return new BusinessException(401, ErrorCode.UNAUTHORIZED, "Authentication failed");
  }
}
