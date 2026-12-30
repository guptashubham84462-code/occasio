package com.occasio.backend.dto.attendance;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record ScanRequest(
    @NotBlank @Size(max = 128) String code, @Size(max = 500) String manualReason) {}
