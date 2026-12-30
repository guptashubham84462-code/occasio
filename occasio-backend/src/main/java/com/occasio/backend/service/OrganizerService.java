package com.occasio.backend.service;

import com.occasio.backend.dto.organizer.OrganizerResponse;
import com.occasio.backend.entity.OrganizerProfile;
import com.occasio.backend.mapper.OrganizerMapper;
import com.occasio.backend.repository.OrganizerProfileRepository;
import com.occasio.backend.security.ResourceAuthorizationService;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class OrganizerService {
  private final OrganizerProfileRepository profiles;
  private final OrganizerMapper mapper;
  private final ResourceAuthorizationService access;

  public OrganizerService(
      OrganizerProfileRepository profiles,
      OrganizerMapper mapper,
      ResourceAuthorizationService access) {
    this.profiles = profiles;
    this.mapper = mapper;
    this.access = access;
  }

  public List<OrganizerResponse> list() {
    return profiles.findAll().stream().map(mapper::map).toList();
  }

  public OrganizerProfile lock() {
    return profiles.lock(access.organizer().id);
  }
}
