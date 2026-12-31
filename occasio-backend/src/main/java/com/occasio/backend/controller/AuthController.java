package com.occasio.backend.controller;

import com.occasio.backend.dto.auth.AuthResponse;
import com.occasio.backend.dto.auth.ForgotPasswordRequest;
import com.occasio.backend.dto.auth.LoginRequest;
import com.occasio.backend.dto.auth.RefreshTokenRequest;
import com.occasio.backend.dto.auth.RegisterRequest;
import com.occasio.backend.dto.auth.ResendOtpRequest;
import com.occasio.backend.dto.auth.ResetPasswordRequest;
import com.occasio.backend.dto.auth.VerifyOtpRequest;
import com.occasio.backend.dto.common.MessageResponse;
import com.occasio.backend.dto.user.UserResponse;
import com.occasio.backend.enums.OtpPurpose;
import com.occasio.backend.exception.BusinessException;
import com.occasio.backend.security.CurrentUserProvider;
import com.occasio.backend.service.AuthService;
import com.occasio.backend.service.RefreshTokenService;
import com.occasio.backend.service.UserService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class AuthController {
  private final AuthService auth;
  private final RefreshTokenService tokens;
  private final CurrentUserProvider me;
  private final UserService users;

  public AuthController(
      AuthService auth, RefreshTokenService tokens, CurrentUserProvider me, UserService users) {
    this.auth = auth;
    this.tokens = tokens;
    this.me = me;
    this.users = users;
  }

  @PostMapping("/auth/register")
  @ResponseStatus(HttpStatus.CREATED)
  public MessageResponse register(@Valid @RequestBody RegisterRequest r) {
    auth.register(r);
    return new MessageResponse("Check your email for a code");
  }

  @PostMapping("/auth/verify-otp")
  public AuthResponse verify(@Valid @RequestBody VerifyOtpRequest r) {
    return auth.verify(r);
  }

  @PostMapping("/auth/login")
  public AuthResponse login(@Valid @RequestBody LoginRequest r) {
    return auth.login(r, false);
  }

  @PostMapping("/auth/admin/login")
  public AuthResponse adminLogin(@Valid @RequestBody LoginRequest r) {
    return auth.login(r, true);
  }

  @PostMapping("/auth/resend-otp")
  public MessageResponse resend(@Valid @RequestBody ResendOtpRequest r) {
    auth.send(r.email(), OtpPurpose.VERIFY);
    return new MessageResponse("If verification is pending, check your inbox and spam folder. Use only the latest code.");
  }

  @PostMapping("/auth/forgot-password")
  public MessageResponse forgot(@Valid @RequestBody ForgotPasswordRequest r) {
    try {
      auth.send(r.email(), OtpPurpose.RESET);
    } catch (BusinessException e) {
      if (e.code != com.occasio.backend.exception.ErrorCode.EMAIL_DELIVERY_FAILED) throw e;
    }
    return new MessageResponse("Recovery request received. If no code arrives, try again later.");
  }

  @PostMapping("/auth/reset-password")
  public MessageResponse reset(@Valid @RequestBody ResetPasswordRequest r) {
    auth.reset(r);
    return new MessageResponse("Password reset");
  }

  @PostMapping("/auth/refresh")
  public AuthResponse refresh(@Valid @RequestBody RefreshTokenRequest r) {
    return tokens.rotate(r.refreshToken());
  }

  @PostMapping("/auth/logout")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  public void logout() {
    tokens.logout(me.current().sessionId());
  }

  @GetMapping("/auth/me")
  public UserResponse current() {
    return users.current();
  }
}
