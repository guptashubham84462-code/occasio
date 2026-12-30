package com.occasio.backend.exception;


public class StorageException extends BusinessException {
  public StorageException() {
    this("Storage unavailable");
  }

  public StorageException(String message) {
    super(503, ErrorCode.UNAVAILABLE, message);
  }
}
