package com.occasio.backend.security;

import static com.occasio.backend.exception.BusinessException.allow;

import com.occasio.backend.entity.Event;
import com.occasio.backend.entity.OrganizerProfile;
import com.occasio.backend.enums.Role;
import com.occasio.backend.repository.OrganizerProfileRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class ResourceAuthorizationService {
  private final CurrentUserProvider me;
  private final OrganizerProfileRepository profiles;

  public ResourceAuthorizationService(CurrentUserProvider me, OrganizerProfileRepository profiles) {
    this.me = me;
    this.profiles = profiles;
  }

  public OrganizerProfile organizer() {
    allow(me.is(Role.ORGANIZER));
    return profiles.findByUserId(me.id());
  }

  public void owner(Event event) {
    allow(event.organizerId.equals(organizer().id));
  }

  public void participant(long id) {
    allow(me.is(Role.PARTICIPANT) && id == me.id());
  }

  public boolean visible(long user, Event event) {
    return me.is(Role.ADMIN)
        || (me.is(Role.PARTICIPANT) ? user == me.id() : event.organizerId.equals(organizer().id));
  }
}
