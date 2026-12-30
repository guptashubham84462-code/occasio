package com.occasio.backend.security;

import static org.junit.jupiter.api.Assertions.*;

import com.occasio.backend.util.SecureTokenGenerator;
import java.util.Base64;
import org.junit.jupiter.api.Test;

public class JwtServiceTest {
  @Test
  void verifiesIssuerAndKey() {
    var jwt = new JwtService(Base64.getEncoder().encodeToString(SecureTokenGenerator.bytes(32)), 5);
    var other =
        new JwtService(Base64.getEncoder().encodeToString(SecureTokenGenerator.bytes(32)), 5);
    String token = jwt.issue(3, 7);
    assertEquals("3", jwt.parse(token).getSubject());
    assertEquals("7", jwt.parse(token).getId());
    assertThrows(io.jsonwebtoken.JwtException.class, () -> other.parse(token));
  }
}
