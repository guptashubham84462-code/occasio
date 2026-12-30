package com.occasio.backend.dto.common;

public record PageResponse<T>(java.util.List<T> content, long totalElements) {}
