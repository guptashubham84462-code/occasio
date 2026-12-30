package com.occasio.backend.security;

import com.occasio.backend.enums.Role;

public record CustomUserDetails(long id, Role role, long sessionId) {}
