package com.occasio.backend.service;

import static com.occasio.backend.exception.BusinessException.state;

import com.occasio.backend.dto.workerpayment.WorkerPaymentResponse;
import com.occasio.backend.entity.WorkerPaymentRecord;
import com.occasio.backend.enums.ApplicationStatus;
import com.occasio.backend.enums.AttendanceStatus;
import com.occasio.backend.enums.NotificationType;
import com.occasio.backend.enums.WorkerPaymentStatus;
import com.occasio.backend.exception.ResourceNotFoundException;
import com.occasio.backend.mapper.WorkerPaymentMapper;
import com.occasio.backend.repository.AttendanceRecordRepository;
import com.occasio.backend.repository.EventRepository;
import com.occasio.backend.repository.WorkApplicationRepository;
import com.occasio.backend.repository.WorkerPaymentRepository;
import com.occasio.backend.security.CurrentUserProvider;
import com.occasio.backend.security.ResourceAuthorizationService;
import java.time.Instant;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class WorkerPaymentService {
  private final WorkApplicationService apps;
  private final WorkerPaymentRepository payments;
  private final WorkerPaymentMapper mapper;
  private final WorkApplicationRepository records;
  private final ResourceAuthorizationService access;
  private final EventRepository events;
  private final AttendanceRecordRepository attendance;
  private final CurrentUserProvider me;
  private final NotificationService notes;

  public WorkerPaymentService(
      WorkApplicationService apps,
      WorkerPaymentRepository payments,
      WorkerPaymentMapper mapper,
      WorkApplicationRepository records,
      ResourceAuthorizationService access,
      EventRepository events,
      AttendanceRecordRepository attendance,
      CurrentUserProvider me,
      NotificationService notes) {
    this.apps = apps;
    this.payments = payments;
    this.mapper = mapper;
    this.records = records;
    this.access = access;
    this.events = events;
    this.attendance = attendance;
    this.me = me;
    this.notes = notes;
  }

  public List<WorkerPaymentResponse> list() {
    return apps.visible().stream()
        .flatMap(a -> payments.findAllByApplicationId(a.id).stream().map(p -> mapper.map(a, p)))
        .toList();
  }

  public WorkerPaymentRecord payment(long id) {
    return payments.findAllByApplicationId(id).stream()
        .findFirst()
        .orElseThrow(ResourceNotFoundException::new);
  }

  public void paid(long id, String reference) {
    var a = records.lock(id);
    access.owner(events.require(a.eventId));
    var p = payment(id);
    state(
        a.status == ApplicationStatus.ACCEPTED
            && attendance.findAllByApplicationId(id).getFirst().status == AttendanceStatus.COMPLETED
            && p.status == WorkerPaymentStatus.PENDING,
        "Payment unavailable");
    p.status = WorkerPaymentStatus.PAID;
    p.reference = reference;
    p.reportedAt = Instant.now();
    p.reportedBy = me.id();
    notes.notify(a.participantId, NotificationType.PAYMENT, "Organizer reported payment");
  }
}
