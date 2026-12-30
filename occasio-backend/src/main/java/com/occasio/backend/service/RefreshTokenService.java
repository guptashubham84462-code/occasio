package com.occasio.backend.service;

import static com.occasio.backend.exception.BusinessException.unauthorized;

import com.occasio.backend.dto.auth.AuthResponse;
import com.occasio.backend.entity.RefreshToken;
import com.occasio.backend.entity.User;
import com.occasio.backend.enums.UserStatus;
import com.occasio.backend.exception.BusinessException;
import com.occasio.backend.repository.RefreshTokenRepository;
import com.occasio.backend.repository.UserRepository;
import com.occasio.backend.security.JwtService;
import com.occasio.backend.util.SecureTokenGenerator;
import java.time.Instant;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class RefreshTokenService {
  private final RefreshTokenRepository sessions;
  private final JwtService jwt;
  private final UserRepository users;

  public RefreshTokenService(
      RefreshTokenRepository sessions, JwtService jwt, UserRepository users) {
    this.sessions = sessions;
    this.jwt = jwt;
    this.users = users;
  }

  @Value("${app.security.refresh-token-days}")
  int days;

  public AuthResponse start(User u, String family) {
    if (u.status != UserStatus.ACTIVE || !u.emailVerified) throw unauthorized();
    String raw = SecureTokenGenerator.token();
    var s = new RefreshToken();
    s.userId = u.id;
    s.familyId = family;
    s.tokenHash = SecureTokenGenerator.hash(raw);
    s.expiresAt = Instant.now().plusSeconds(days * 86400L);
    sessions.save(s);
    return new AuthResponse(jwt.issue(u.id, s.id), raw);
  }

  // Reuse revokes the entire token family, even when the request returns 401.
  @Transactional(noRollbackFor = BusinessException.class)
  public AuthResponse rotate(String raw) {
    var old =
        sessions
            .findByTokenHash(SecureTokenGenerator.hash(raw))
            .orElseThrow(BusinessException::unauthorized);
    if (old.revokedAt != null) {
      sessions.findAllByFamilyId(old.familyId).forEach(s -> s.revokedAt = Instant.now());
      throw unauthorized();
    }
    if (!old.expiresAt.isAfter(Instant.now())) throw unauthorized();
    old.revokedAt = Instant.now();
    return start(users.lock(old.userId), old.familyId);
  }

  public void logout(long id) {
    var s = sessions.lock(id);
    sessions.findAllByFamilyId(s.familyId).forEach(x -> x.revokedAt = Instant.now());
  }

  public void revoke(long user) {
    sessions.findAllByUserId(user).forEach(s -> s.revokedAt = Instant.now());
  }
}
