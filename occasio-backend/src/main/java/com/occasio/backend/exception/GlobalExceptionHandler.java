package com.occasio.backend.exception;

import java.util.HashMap;
import java.util.Map;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
public class GlobalExceptionHandler {

  @ExceptionHandler(BusinessException.class)
  ResponseEntity<ErrorResponse> error(BusinessException e) {
    return ResponseEntity.status(e.status)
        .body(new ErrorResponse(e.getMessage(), e.code, Map.of()));
  }

  @ExceptionHandler(MethodArgumentNotValidException.class)
  ResponseEntity<ErrorResponse> validation(MethodArgumentNotValidException e) {
    Map<String, String> fields = new HashMap<>();
    e.getFieldErrors().forEach(f -> fields.put(f.getField(), f.getDefaultMessage()));
    return ResponseEntity.badRequest()
        .body(new ErrorResponse("Check your input", ErrorCode.INVALID_INPUT, fields));
  }

  @ExceptionHandler({
    org.springframework.dao.DataIntegrityViolationException.class,
    org.springframework.dao.ConcurrencyFailureException.class
  })
  ResponseEntity<ErrorResponse> conflict() {
    return error(new ConflictException());
  }

  @ExceptionHandler({
    org.springframework.http.converter.HttpMessageNotReadableException.class,
    org.springframework.web.method.annotation.MethodArgumentTypeMismatchException.class,
    org.springframework.web.bind.MissingRequestHeaderException.class,
    org.springframework.web.multipart.support.MissingServletRequestPartException.class,
    org.springframework.web.multipart.MaxUploadSizeExceededException.class,
    IllegalArgumentException.class
  })
  ResponseEntity<ErrorResponse> invalid() {
    return error(new BusinessException(400, ErrorCode.INVALID_INPUT, "Invalid request"));
  }
}
