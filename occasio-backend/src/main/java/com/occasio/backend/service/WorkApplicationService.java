package com.occasio.backend.service;

import static com.occasio.backend.exception.BusinessException.check;
import static com.occasio.backend.exception.BusinessException.state;

import com.occasio.backend.dto.application.WorkApplicationRequest;
import com.occasio.backend.dto.application.WorkApplicationResponse;
import com.occasio.backend.entity.AttendanceRecord;
import com.occasio.backend.entity.WorkApplication;
import com.occasio.backend.entity.WorkerPaymentRecord;
import com.occasio.backend.enums.ApplicationStatus;
import com.occasio.backend.enums.AttendanceStatus;
import com.occasio.backend.enums.EventType;
import com.occasio.backend.enums.NotificationType;
import com.occasio.backend.enums.Role;
import com.occasio.backend.enums.WorkPassStatus;
import com.occasio.backend.enums.WorkerPaymentStatus;
import com.occasio.backend.mapper.WorkApplicationMapper;
import com.occasio.backend.repository.AttendanceRecordRepository;
import com.occasio.backend.repository.EventRepository;
import com.occasio.backend.repository.WorkApplicationRepository;
import com.occasio.backend.repository.WorkPayEventDetailsRepository;
import com.occasio.backend.repository.WorkerPaymentRepository;
import com.occasio.backend.security.CurrentUserProvider;
import com.occasio.backend.security.ResourceAuthorizationService;
import java.time.Instant;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class WorkApplicationService {
  private final WorkApplicationRepository apps;
  private final WorkApplicationMapper mapper;
  private final ResourceAuthorizationService access;
  private final CurrentUserProvider me;
  private final EventRepository events;
  private final WorkPayEventDetailsRepository work;
  private final WorkPassService passes;
  private final AttendanceRecordRepository attendance;
  private final WorkerPaymentRepository payments;
  private final NotificationService notes;

  public WorkApplicationService(
      WorkApplicationRepository apps,
      WorkApplicationMapper mapper,
      ResourceAuthorizationService access,
      CurrentUserProvider me,
      EventRepository events,
      WorkPayEventDetailsRepository work,
      WorkPassService passes,
      AttendanceRecordRepository attendance,
      WorkerPaymentRepository payments,
      NotificationService notes) {
    this.apps = apps;
    this.mapper = mapper;
    this.access = access;
    this.me = me;
    this.events = events;
    this.work = work;
    this.passes = passes;
    this.attendance = attendance;
    this.payments = payments;
    this.notes = notes;
  }

  public List<WorkApplication> visible() {
    if (me.is(Role.PARTICIPANT)) return apps.findAllByParticipantId(me.id());
    if (me.is(Role.ADMIN)) return apps.findAll();
    return events.findAllByOrganizerId(access.organizer().id).stream()
        .flatMap(e -> apps.findAllByEventId(e.id).stream())
        .toList();
  }

  public List<WorkApplicationResponse> list() {
    return visible().stream().map(mapper::map).toList();
  }

  public void apply(WorkApplicationRequest r) {
    var e = events.lock(r.eventId());
    EventService.open(e, EventType.WORK);
    var w = work.require(e.id);
    state(w.positions > w.acceptedCount, "No positions left");
    var a = new WorkApplication();
    a.participantId = me.id();
    a.skills = r.skills();
    a.eventId = e.id;
    a.agreedHours = w.hours;
    a.agreedPayPaise = w.payPaise;
    apps.save(a);
  }

  public void withdraw(long id) {
    var a = apps.lock(id);
    access.participant(a.participantId);
    state(a.status == ApplicationStatus.PENDING, "Cannot withdraw");
    a.status = ApplicationStatus.WITHDRAWN;
  }

  public void decide(long id, ApplicationStatus decision) {
    var a = apps.lock(id);
    var e = events.lock(a.eventId);
    access.owner(e);
    EventService.open(e, EventType.WORK);
    state(a.status == ApplicationStatus.PENDING, "Already decided");
    check(
        decision == ApplicationStatus.ACCEPTED || decision == ApplicationStatus.REJECTED,
        "Invalid decision");
    a.status = decision;
    a.decidedBy = me.id();
    a.decidedAt = Instant.now();
    if (decision == ApplicationStatus.ACCEPTED) {
      var w = work.lock(e.id);
      state(w.positions > w.acceptedCount, "No positions left");
      w.acceptedCount++;
      passes.issue(id);
      var t = new AttendanceRecord();
      t.applicationId = id;
      attendance.save(t);
      var p = new WorkerPaymentRecord();
      p.applicationId = id;
      p.amountPaise = a.agreedPayPaise;
      payments.save(p);
    }
    notes.notify(a.participantId, NotificationType.APPLICATION, e.title + ": " + decision);
  }

  public void cancelEvent(long event) {
    for (var a : apps.findAllByEventId(event)) {
      if (a.status == ApplicationStatus.ACCEPTED) {
        var t = attendance.findAllByApplicationId(a.id).getFirst();
        if (t.status != AttendanceStatus.COMPLETED) passes.close(a.id, WorkPassStatus.CANCELLED);
        if (t.checkInAt == null) {
          var p = payments.findAllByApplicationId(a.id).getFirst();
          if (p.status == WorkerPaymentStatus.PENDING) p.status = WorkerPaymentStatus.CANCELLED;
          t.status = AttendanceStatus.ABSENT;
          a.status = ApplicationStatus.CANCELLED;
        }
      } else if (a.status == ApplicationStatus.PENDING) a.status = ApplicationStatus.CANCELLED;
      notes.notify(a.participantId, NotificationType.EVENT, "Work event cancelled");
    }
  }
}
