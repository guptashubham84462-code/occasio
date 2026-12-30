package com.occasio.backend.mapper;

import com.occasio.backend.dto.organizer.OrganizerResponse;
import com.occasio.backend.entity.OrganizerProfile;
import com.occasio.backend.repository.UserRepository;
import org.springframework.stereotype.Component;

@Component
public class OrganizerMapper {
  private final UserRepository users;

  public OrganizerMapper(UserRepository users) {
    this.users = users;
  }

  public OrganizerResponse map(OrganizerProfile p) {
    return new OrganizerResponse(
        p.id,
        p.organizerName,
        users.require(p.userId).email,
        p.verificationStatus,
        p.verificationNote);
  }
}
