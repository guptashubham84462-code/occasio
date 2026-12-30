package com.occasio.backend.service;

import com.occasio.backend.entity.OtpVerification;
import com.occasio.backend.entity.User;
import com.occasio.backend.enums.OtpPurpose;
import com.occasio.backend.exception.BusinessException;
import com.occasio.backend.exception.ErrorCode;
import com.occasio.backend.integration.mail.EmailClient;
import com.occasio.backend.repository.OtpVerificationRepository;
import com.occasio.backend.util.SecureTokenGenerator;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class OtpService {
  private final OtpVerificationRepository codes;
  private final EmailClient mail;

  public OtpService(OtpVerificationRepository codes, EmailClient mail) {
    this.codes = codes;
    this.mail = mail;
  }

  @Value("${app.security.otp-pepper}")
  String pepper;

  @Value("${app.security.otp-expiry-minutes}")
  int lifetime;

  @Value("${app.security.otp-max-attempts}")
  int max;

  @Value("${app.security.otp-resend-cooldown-seconds}")
  int cooldown;

  private String hash(long user, OtpPurpose purpose, String otp) {
    return SecureTokenGenerator.mac(
        pepper, (user + ":" + purpose + ":" + otp).getBytes(StandardCharsets.UTF_8));
  }

  public void requireDelivery() {
    mail.requireEnabled();
  }

  public void send(User u, OtpPurpose purpose) {
    var last = codes.findFirstByUserIdAndPurposeOrderByIdDesc(u.id, purpose);
    Instant now = Instant.now();
    if (last.isPresent()) {
      var old = last.get();
      if (old.consumedAt == null && old.createdAt.plusSeconds(cooldown).isAfter(now)) {
        // Recovery responses must not reveal whether the account exists.
        if (purpose == OtpPurpose.RESET) return;
        throw new BusinessException(429, ErrorCode.RATE_LIMITED,
            "A verification code was requested recently. Wait a minute before requesting another.");
      }
      old.consumedAt = now;
    }
    String otp = SecureTokenGenerator.otp();
    var v = new OtpVerification();
    v.userId = u.id;
    v.purpose = purpose;
    v.otpHash = hash(u.id, purpose, otp);
    v.expiresAt = now.plusSeconds(60L * lifetime);
    codes.saveAndFlush(v);
    mail.send(
        u.email,
        purpose == OtpPurpose.VERIFY ? "Verify your Occasio email" : "Reset your Occasio password",
        "Your code is " + otp + ". It expires in " + lifetime + " minutes.\n\n"
            + (purpose == OtpPurpose.VERIFY
                ? "Enter this code in Occasio to verify your email."
                : "Enter this code in Occasio to reset your password.")
            + "\nNever share this code. If you did not make this request, ignore this email.");
  }

  public boolean verify(User u, OtpPurpose purpose, String otp) {
    var v = codes.findFirstByUserIdAndPurposeOrderByIdDesc(u.id, purpose).orElse(null);
    if (v == null
        || v.consumedAt != null
        || v.attempts >= max
        || !v.expiresAt.isAfter(Instant.now())) return false;
    v.attempts++;
    if (!SecureTokenGenerator.equal(v.otpHash, hash(u.id, purpose, otp))) return false;
    v.consumedAt = Instant.now();
    return true;
  }

  public void invalidate(long user) {
    for (var v : codes.findAllByUserId(user))
      if (v.consumedAt == null) v.consumedAt = Instant.now();
  }
}
