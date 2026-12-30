package com.occasio.backend.service;

import com.occasio.backend.dto.common.MessageResponse;
import com.occasio.backend.dto.user.ProfileResponse;
import com.occasio.backend.dto.user.UpdateProfileRequest;
import com.occasio.backend.dto.user.UserResponse;
import com.occasio.backend.enums.OtpPurpose;
import com.occasio.backend.mapper.UserMapper;
import com.occasio.backend.repository.UserRepository;
import com.occasio.backend.security.CurrentUserProvider;
import com.occasio.backend.util.EmailNormalizer;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class UserService {
  private final CurrentUserProvider me;
  private final UserRepository users;
  private final UserMapper mapper;
  private final RefreshTokenService tokens;
  private final OtpService otp;

  public UserService(
      CurrentUserProvider me,
      UserRepository users,
      UserMapper mapper,
      RefreshTokenService tokens,
      OtpService otp) {
    this.me = me;
    this.users = users;
    this.mapper = mapper;
    this.tokens = tokens;
    this.otp = otp;
  }

  public UserResponse current() {
    return mapper.map(users.require(me.id()));
  }

  public ProfileResponse profile() {
    return mapper.profile(users.require(me.id()));
  }

  public MessageResponse update(UpdateProfileRequest r) {
    var u = users.lock(me.id());
    u.phone = r.phone();
    u.upiId = r.upiId();
    String email = EmailNormalizer.normalize(r.email());
    if (!email.equals(u.email)) {
      otp.invalidate(u.id);
      u.email = email;
      u.emailVerified = false;
      tokens.revoke(u.id);
      otp.send(u, OtpPurpose.VERIFY);
      return new MessageResponse("Verify your new email to sign in");
    }
    return new MessageResponse("Profile saved");
  }
}
