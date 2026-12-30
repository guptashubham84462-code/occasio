package com.occasio.backend.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.HashMap;
import java.util.Map;
import org.springframework.web.filter.OncePerRequestFilter;

public class RateLimitFilter extends OncePerRequestFilter {
  private final Map<String, Integer> counts = new HashMap<>();
  private long minute;

  public synchronized boolean allowed(String key, int limit) {
    long now = System.currentTimeMillis() / 60000;
    if (now != minute) {
      minute = now;
      counts.clear();
    }
    return (counts.size() < 50000 || counts.containsKey(key))
        && counts.merge(key, 1, Integer::sum) <= limit;
  }

  protected void doFilterInternal(
      HttpServletRequest req, HttpServletResponse res, FilterChain chain)
      throws IOException, ServletException {
    if (req.getServletPath().startsWith("/auth/")
        && req.getMethod().equals("POST")
        && !allowed(req.getRemoteAddr(), 30)) {
      res.setStatus(429);
      res.setContentType("application/json");
      res.getWriter().write("{\"message\":\"Too many attempts\"}");
      return;
    }
    chain.doFilter(req, res);
  }
}
