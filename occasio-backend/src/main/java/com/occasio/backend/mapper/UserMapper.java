package com.occasio.backend.mapper;

import com.occasio.backend.dto.user.ProfileResponse;
import com.occasio.backend.dto.user.UserResponse;
import com.occasio.backend.entity.User;
import com.occasio.backend.enums.Role;
import com.occasio.backend.repository.OrganizerProfileRepository;
import org.springframework.stereotype.Component;

@Component
public class UserMapper {
  private final OrganizerProfileRepository profiles;

  public UserMapper(OrganizerProfileRepository profiles) {
    this.profiles = profiles;
  }

  public UserResponse map(User u) {
    var p = u.role == Role.ORGANIZER ? profiles.findByUserId(u.id) : null;
    return new UserResponse(
        u.id,
        u.name,
        u.email,
        u.role,
        u.status,
        p == null ? null : p.organizerName,
        p == null ? null : p.verificationStatus);
  }

  public ProfileResponse profile(User u) {
    return new ProfileResponse(u.name, u.email, u.phone, u.upiId);
  }
}
