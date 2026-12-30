package com.occasio.backend.exception;


public class ConflictException extends BusinessException {
  public ConflictException() {
    this("Conflicting request");
  }

  public ConflictException(String message) {
    super(409, ErrorCode.CONFLICT, message);
  }
}
