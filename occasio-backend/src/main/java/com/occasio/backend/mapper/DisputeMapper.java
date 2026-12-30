package com.occasio.backend.mapper;

import com.occasio.backend.dto.dispute.DisputeResponse;
import com.occasio.backend.entity.PaymentDispute;
import com.occasio.backend.repository.AttendanceRecordRepository;
import com.occasio.backend.repository.DisputeDecisionRepository;
import com.occasio.backend.repository.EventRepository;
import com.occasio.backend.repository.UserRepository;
import com.occasio.backend.repository.WorkApplicationRepository;
import com.occasio.backend.repository.WorkerPaymentRepository;
import org.springframework.stereotype.Component;

@Component
public class DisputeMapper {
  private final WorkerPaymentRepository payments;
  private final WorkApplicationRepository apps;
  private final UserRepository users;
  private final EventRepository events;
  private final EventMapper mapper;
  private final AttendanceRecordRepository attendance;
  private final DisputeDecisionRepository decisions;

  public DisputeMapper(
      WorkerPaymentRepository payments,
      WorkApplicationRepository apps,
      UserRepository users,
      EventRepository events,
      EventMapper mapper,
      AttendanceRecordRepository attendance,
      DisputeDecisionRepository decisions) {
    this.payments = payments;
    this.apps = apps;
    this.users = users;
    this.events = events;
    this.mapper = mapper;
    this.attendance = attendance;
    this.decisions = decisions;
  }

  public DisputeResponse map(PaymentDispute d) {
    var p = payments.require(d.workerPaymentId);
    var a = apps.require(p.applicationId);
    return new DisputeResponse(
        d.id,
        a.id,
        mapper.map(events.require(a.eventId)),
        users.require(a.participantId).name,
        d.description,
        d.status,
        decisions.findAllByDisputeId(d.id).stream().map(x -> x.note).findFirst().orElse(null),
        attendance.findAllByApplicationId(a.id).getFirst().status,
        p.reference);
  }
}
