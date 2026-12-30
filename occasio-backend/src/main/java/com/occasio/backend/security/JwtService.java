package com.occasio.backend.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import java.time.Instant;
import java.util.Base64;
import java.util.Date;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

@Service
public class JwtService {
  private final javax.crypto.SecretKey key;
  private final int minutes;

  public JwtService(
      @Value("${app.security.jwt-secret-base64}") String secret,
      @Value("${app.security.access-token-minutes}") int minutes) {
    key = Keys.hmacShaKeyFor(Base64.getDecoder().decode(secret));
    this.minutes = minutes;
  }

  public String issue(long user, long session) {
    Instant now = Instant.now();
    return Jwts.builder()
        .issuer("occasio")
        .subject(Long.toString(user))
        .id(Long.toString(session))
        .issuedAt(Date.from(now))
        .expiration(Date.from(now.plusSeconds(60L * minutes)))
        .signWith(key)
        .compact();
  }

  public Claims parse(String token) {
    return Jwts.parser()
        .verifyWith(key)
        .requireIssuer("occasio")
        .build()
        .parseSignedClaims(token)
        .getPayload();
  }
}
