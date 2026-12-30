package com.occasio.backend.dto.auth;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record ResetPasswordRequest(
    @NotBlank @Email @Size(max = 254) String email,
    @NotNull @Pattern(regexp = "[0-9]{6}") String otp,
    @NotBlank @Size(min = 8, max = 72) String newPassword) {}
