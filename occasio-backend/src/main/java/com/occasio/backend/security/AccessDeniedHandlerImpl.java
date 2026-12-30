package com.occasio.backend.security;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import org.springframework.security.access.AccessDeniedException;

public class AccessDeniedHandlerImpl
    implements org.springframework.security.web.access.AccessDeniedHandler {
  public void handle(
      HttpServletRequest request, HttpServletResponse response, AccessDeniedException ex)
      throws IOException {
    response.setStatus(403);
    response.setContentType("application/json");
    response.getWriter().write("{\"message\":\"Forbidden\"}");
  }
}
