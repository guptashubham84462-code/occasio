package com.occasio.backend.repository;

import com.occasio.backend.entity.OrganizerProfile;
import java.util.List;

public interface OrganizerProfileRepository extends LockedRepository<OrganizerProfile> {
  long countByVerificationStatus(com.occasio.backend.enums.VerificationStatus status);

  List<OrganizerProfile> findAllByUserId(Long userId);

  OrganizerProfile findByUserId(long user);
}
