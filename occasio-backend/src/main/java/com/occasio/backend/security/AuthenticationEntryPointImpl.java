package com.occasio.backend.security;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import org.springframework.security.core.AuthenticationException;

public class AuthenticationEntryPointImpl
    implements org.springframework.security.web.AuthenticationEntryPoint {
  public void commence(
      HttpServletRequest request, HttpServletResponse response, AuthenticationException ex)
      throws IOException {
    response.setStatus(401);
    response.setContentType("application/json");
    response.getWriter().write("{\"message\":\"Sign in required\"}");
  }
}
