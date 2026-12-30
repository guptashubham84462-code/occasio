package com.occasio.backend.dto.user;

import com.occasio.backend.enums.UserStatus;
import jakarta.validation.constraints.NotNull;

public record UserStatusRequest(@NotNull UserStatus status) {}
