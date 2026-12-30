package com.occasio.backend.mapper;

import com.occasio.backend.dto.application.WorkApplicationResponse;
import com.occasio.backend.entity.WorkApplication;
import com.occasio.backend.enums.ApplicationStatus;
import com.occasio.backend.enums.Role;
import com.occasio.backend.repository.EventRepository;
import com.occasio.backend.repository.UserRepository;
import com.occasio.backend.security.CurrentUserProvider;
import com.occasio.backend.service.EventService;
import org.springframework.stereotype.Component;

@Component
public class WorkApplicationMapper {
  private final UserRepository users;
  private final EventMapper events;
  private final EventRepository records;
  private final CurrentUserProvider me;

  public WorkApplicationMapper(
      UserRepository users, EventMapper events, EventRepository records, CurrentUserProvider me) {
    this.users = users;
    this.events = events;
    this.records = records;
    this.me = me;
  }

  public WorkApplicationResponse map(WorkApplication a) {
    var u = users.require(a.participantId);
    return new WorkApplicationResponse(
        a.id,
        events.map(records.require(a.eventId)),
        u.name,
        a.skills,
        a.status,
        a.createdAt.atZone(EventService.INDIA).toLocalDate(),
        me.is(Role.ORGANIZER) && a.status == ApplicationStatus.ACCEPTED ? u.phone : null);
  }
}
