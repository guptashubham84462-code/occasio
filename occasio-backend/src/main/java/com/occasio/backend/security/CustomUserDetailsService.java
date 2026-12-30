package com.occasio.backend.security;

import static com.occasio.backend.exception.BusinessException.unauthorized;

import com.occasio.backend.enums.UserStatus;
import com.occasio.backend.repository.RefreshTokenRepository;
import com.occasio.backend.repository.UserRepository;
import java.time.Instant;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class CustomUserDetailsService {
  private final UserRepository users;
  private final RefreshTokenRepository sessions;
  private final JwtService jwt;

  public CustomUserDetailsService(
      UserRepository users, RefreshTokenRepository sessions, JwtService jwt) {
    this.users = users;
    this.sessions = sessions;
    this.jwt = jwt;
  }

  public CustomUserDetails load(String token) {
    var claims = jwt.parse(token);
    var session = sessions.require(Long.parseLong(claims.getId()));
    var u = users.require(session.userId);
    if (!claims.getSubject().equals(u.id.toString())
        || session.revokedAt != null
        || !session.expiresAt.isAfter(Instant.now())
        || !u.emailVerified
        || u.status != UserStatus.ACTIVE) throw unauthorized();
    return new CustomUserDetails(u.id, u.role, session.id);
  }
}
