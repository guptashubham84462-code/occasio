package com.occasio.backend.dto.user;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record UpdateProfileRequest(
    @NotBlank @Email @Size(max = 254) String email,
    @NotBlank @Pattern(regexp = "[+0-9 ()-]{7,20}") String phone,
    @Pattern(regexp = "[a-zA-Z0-9._-]{2,120}@[a-zA-Z0-9.-]{2,50}|") String upiId) {}
