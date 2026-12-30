package com.occasio.backend.mapper;

import com.occasio.backend.dto.workerpayment.WorkerPaymentResponse;
import com.occasio.backend.entity.WorkApplication;
import com.occasio.backend.entity.WorkerPaymentRecord;
import com.occasio.backend.enums.ApplicationStatus;
import com.occasio.backend.enums.AttendanceStatus;
import com.occasio.backend.enums.Role;
import com.occasio.backend.repository.AttendanceRecordRepository;
import com.occasio.backend.repository.EventRepository;
import com.occasio.backend.repository.UserRepository;
import com.occasio.backend.security.CurrentUserProvider;
import com.occasio.backend.util.MoneyUtils;
import org.springframework.stereotype.Component;

@Component
public class WorkerPaymentMapper {
  private final EventMapper mapper;
  private final EventRepository events;
  private final UserRepository users;
  private final AttendanceRecordRepository attendance;
  private final CurrentUserProvider me;

  public WorkerPaymentMapper(
      EventMapper mapper,
      EventRepository events,
      UserRepository users,
      AttendanceRecordRepository attendance,
      CurrentUserProvider me) {
    this.mapper = mapper;
    this.events = events;
    this.users = users;
    this.attendance = attendance;
    this.me = me;
  }

  public WorkerPaymentResponse map(WorkApplication a, WorkerPaymentRecord p) {
    var e = mapper.map(events.require(a.eventId));
    var u = users.require(a.participantId);
    String payTo =
        me.is(Role.ORGANIZER) && a.status == ApplicationStatus.ACCEPTED
            ? (u.upiId == null || u.upiId.isBlank() ? u.phone : u.upiId)
            : null;
    return new WorkerPaymentResponse(
        a.id,
        e,
        u.name,
        e.organizerName(),
        MoneyUtils.rupees(p.amountPaise),
        p.status,
        p.reference,
        payTo,
        attendance.findAllByApplicationId(a.id).getFirst().status == AttendanceStatus.COMPLETED);
  }
}
