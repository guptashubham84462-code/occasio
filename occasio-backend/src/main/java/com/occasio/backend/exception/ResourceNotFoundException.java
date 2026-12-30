package com.occasio.backend.exception;


public class ResourceNotFoundException extends BusinessException {
  public ResourceNotFoundException() {
    this("Record not found");
  }

  public ResourceNotFoundException(String message) {
    super(404, ErrorCode.NOT_FOUND, message);
  }
}
