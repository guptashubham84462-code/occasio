package com.occasio.backend.repository;

import com.occasio.backend.entity.OrganizerProfile;
import java.util.List;

public interface OrganizerProfileRepository extends LockedRepository<OrganizerProfile> {
  List<OrganizerProfile> findAllByUserId(Long userId);

  OrganizerProfile findByUserId(long user);
}
