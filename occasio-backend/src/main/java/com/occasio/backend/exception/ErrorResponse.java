package com.occasio.backend.exception;

import java.util.Map;

public record ErrorResponse(String message, ErrorCode code, Map<String, String> errors) {}
