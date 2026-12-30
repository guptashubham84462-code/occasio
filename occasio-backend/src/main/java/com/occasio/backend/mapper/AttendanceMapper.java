package com.occasio.backend.mapper;

import com.occasio.backend.dto.attendance.AttendanceResponse;
import com.occasio.backend.dto.attendance.WorkPassResponse;
import com.occasio.backend.entity.AttendanceRecord;
import com.occasio.backend.entity.WorkApplication;
import com.occasio.backend.enums.Role;
import com.occasio.backend.repository.EventRepository;
import com.occasio.backend.repository.UserRepository;
import com.occasio.backend.security.CurrentUserProvider;
import com.occasio.backend.service.WorkPassService;
import org.springframework.stereotype.Component;

@Component
public class AttendanceMapper {
  private final EventMapper mapper;
  private final EventRepository events;
  private final UserRepository users;
  private final WorkPassService passes;
  private final CurrentUserProvider me;

  public AttendanceMapper(
      EventMapper mapper,
      EventRepository events,
      UserRepository users,
      WorkPassService passes,
      CurrentUserProvider me) {
    this.mapper = mapper;
    this.events = events;
    this.users = users;
    this.passes = passes;
    this.me = me;
  }

  public AttendanceResponse map(WorkApplication a, AttendanceRecord t) {
    var pass = me.is(Role.PARTICIPANT) ? passes.show(a.id) : new WorkPassResponse(null, null);
    return new AttendanceResponse(
        a.id,
        mapper.map(events.require(a.eventId)),
        users.require(a.participantId).name,
        pass.code(),
        t.status,
        t.checkInAt,
        t.checkOutAt,
        pass.qrImage());
  }
}
