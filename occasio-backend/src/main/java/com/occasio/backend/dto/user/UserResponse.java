package com.occasio.backend.dto.user;

import com.occasio.backend.enums.Role;
import com.occasio.backend.enums.UserStatus;
import com.occasio.backend.enums.VerificationStatus;

public record UserResponse(
    long id,
    String name,
    String email,
    Role role,
    UserStatus status,
    String organizerName,
    VerificationStatus verificationStatus) {}
