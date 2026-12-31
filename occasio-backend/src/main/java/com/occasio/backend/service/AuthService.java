package com.occasio.backend.service;

import static com.occasio.backend.exception.BusinessException.allow;
import static com.occasio.backend.exception.BusinessException.check;
import static com.occasio.backend.exception.BusinessException.unauthorized;

import com.occasio.backend.dto.auth.AuthResponse;
import com.occasio.backend.dto.auth.LoginRequest;
import com.occasio.backend.dto.auth.RegisterRequest;
import com.occasio.backend.dto.auth.ResetPasswordRequest;
import com.occasio.backend.dto.auth.VerifyOtpRequest;
import com.occasio.backend.entity.OrganizerProfile;
import com.occasio.backend.entity.User;
import com.occasio.backend.entity.VerificationSubmission;
import com.occasio.backend.enums.OtpPurpose;
import com.occasio.backend.enums.Role;
import com.occasio.backend.enums.UserStatus;
import com.occasio.backend.exception.BusinessException;
import com.occasio.backend.exception.ConflictException;
import com.occasio.backend.exception.ErrorCode;
import com.occasio.backend.repository.OrganizerProfileRepository;
import com.occasio.backend.repository.UserRepository;
import com.occasio.backend.repository.VerificationSubmissionRepository;
import com.occasio.backend.security.RateLimitFilter;
import com.occasio.backend.util.EmailNormalizer;
import java.nio.charset.StandardCharsets;
import java.util.UUID;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class AuthService {
  private final UserRepository users;
  private final OrganizerProfileRepository profiles;
  private final VerificationSubmissionRepository submissions;
  private final PasswordEncoder encoder;
  private final OtpService otp;
  private final RefreshTokenService tokens;

  public AuthService(
      UserRepository users,
      OrganizerProfileRepository profiles,
      VerificationSubmissionRepository submissions,
      PasswordEncoder encoder,
      OtpService otp,
      RefreshTokenService tokens) {
    this.users = users;
    this.profiles = profiles;
    this.submissions = submissions;
    this.encoder = encoder;
    this.otp = otp;
    this.tokens = tokens;
  }

  private final RateLimitFilter attempts = new RateLimitFilter();

  private String email(String value) {
    String key = EmailNormalizer.normalize(value);
    if (!attempts.allowed(key, 12))
      throw new BusinessException(429, ErrorCode.RATE_LIMITED, "Try again later");
    return key;
  }

  private String password(String raw) {
    check(raw.getBytes(StandardCharsets.UTF_8).length <= 72, "Password exceeds 72 bytes");
    return encoder.encode(raw);
  }

  public void register(RegisterRequest r) {
    check(r.role() != Role.ADMIN, "Invalid role");
    otp.requireDelivery();
    var u = new User();
    u.email = email(r.email());
    u.name = r.name().strip();
    u.phone = r.phone();
    u.passwordHash = password(r.password());
    u.role = r.role();
    // Keep the unique indexes authoritative. Only resume a pending signup with matching
    // credentials, and never replace its password, role, contact details or current OTP.
    if (users.existsByEmailOrPhone(u.email, u.phone)) {
      var pending = users.findByEmail(u.email)
          .filter(existing -> existing.status == UserStatus.ACTIVE && !existing.emailVerified)
          .filter(existing -> u.email.equals(existing.email) && u.phone.equals(existing.phone)
              && u.role == existing.role);
      if (pending.isPresent() && encoder.matches(r.password(), pending.get().passwordHash)) {
        throw new BusinessException(403, ErrorCode.EMAIL_NOT_VERIFIED,
            "Finish verifying your email. You can request a new code.");
      }
      throw new ConflictException("Email or phone is already in use. Sign in with the original "
          + "email to continue verification, or use a different email and phone.");
    }
    users.save(u);
    if (u.role == Role.ORGANIZER) {
      var p = new OrganizerProfile();
      p.userId = u.id;
      p.organizerName = u.name;
      profiles.save(p);
      var v = new VerificationSubmission();
      v.organizerId = p.id;
      submissions.save(v);
    }
    otp.send(u, OtpPurpose.VERIFY);
  }

  public AuthResponse login(LoginRequest r, boolean admin) {
    var u = users.findByEmail(email(r.email())).orElseThrow(BusinessException::unauthorized);
    if ((u.role == Role.ADMIN) != admin
        || r.password().getBytes(StandardCharsets.UTF_8).length > 72
        || !encoder.matches(r.password(), u.passwordHash)) throw unauthorized();
    allow(u.status == UserStatus.ACTIVE);
    if (!u.emailVerified)
      throw new BusinessException(403, ErrorCode.EMAIL_NOT_VERIFIED, "Verify your email");
    return tokens.start(u, UUID.randomUUID().toString());
  }

  public void send(String address, OtpPurpose purpose) {
    otp.requireDelivery();
    users
        .findByEmail(email(address))
        .filter(
            u -> u.status == UserStatus.ACTIVE && u.emailVerified == (purpose == OtpPurpose.RESET))
        .ifPresent(u -> otp.send(u, purpose));
  }

  // Persist failed OTP attempts even on validation errors.
  @Transactional(noRollbackFor = BusinessException.class)
  public AuthResponse verify(VerifyOtpRequest r) {
    var u = users.findByEmail(email(r.email())).orElseThrow(BusinessException::unauthorized);
    check(
        !u.emailVerified
            && u.status == UserStatus.ACTIVE
            && otp.verify(u, OtpPurpose.VERIFY, r.otp()),
        "Invalid or expired code");
    u.emailVerified = true;
    return tokens.start(u, UUID.randomUUID().toString());
  }

  // Persist failed OTP attempts even on validation errors.
  @Transactional(noRollbackFor = BusinessException.class)
  public void reset(ResetPasswordRequest r) {
    var u = users.findByEmail(email(r.email())).orElseThrow(BusinessException::unauthorized);
    check(u.emailVerified && otp.verify(u, OtpPurpose.RESET, r.otp()), "Invalid or expired code");
    u.passwordHash = password(r.newPassword());
    otp.invalidate(u.id);
    tokens.revoke(u.id);
  }
}
