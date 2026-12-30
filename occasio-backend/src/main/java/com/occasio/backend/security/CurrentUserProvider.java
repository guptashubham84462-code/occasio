package com.occasio.backend.security;

import com.occasio.backend.enums.Role;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

@Component
public class CurrentUserProvider {
  public CurrentUserProvider() {}

  public CustomUserDetails current() {
    return (CustomUserDetails)
        SecurityContextHolder.getContext().getAuthentication().getPrincipal();
  }

  public long id() {
    return current().id();
  }

  public boolean is(Role role) {
    return current().role() == role;
  }
}
