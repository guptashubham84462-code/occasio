package com.occasio.backend.service;

import static com.occasio.backend.exception.BusinessException.check;
import static com.occasio.backend.exception.BusinessException.state;

import com.occasio.backend.dto.dispute.DisputeResponse;
import com.occasio.backend.dto.dispute.ResolveDisputeRequest;
import com.occasio.backend.entity.DisputeDecision;
import com.occasio.backend.entity.PaymentDispute;
import com.occasio.backend.enums.DisputeStatus;
import com.occasio.backend.enums.NotificationType;
import com.occasio.backend.enums.Role;
import com.occasio.backend.enums.WorkerPaymentStatus;
import com.occasio.backend.mapper.DisputeMapper;
import com.occasio.backend.repository.DisputeDecisionRepository;
import com.occasio.backend.repository.PaymentDisputeRepository;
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
public class DisputeService {
  private final PaymentDisputeRepository disputes;
  private final DisputeDecisionRepository decisions;
  private final DisputeMapper mapper;
  private final CurrentUserProvider me;
  private final WorkApplicationRepository apps;
  private final ResourceAuthorizationService access;
  private final WorkerPaymentService service;
  private final WorkerPaymentRepository payments;
  private final AuditLogService audit;
  private final NotificationService notes;

  public DisputeService(
      PaymentDisputeRepository disputes,
      DisputeDecisionRepository decisions,
      DisputeMapper mapper,
      CurrentUserProvider me,
      WorkApplicationRepository apps,
      ResourceAuthorizationService access,
      WorkerPaymentService service,
      WorkerPaymentRepository payments,
      AuditLogService audit,
      NotificationService notes) {
    this.disputes = disputes;
    this.decisions = decisions;
    this.mapper = mapper;
    this.me = me;
    this.apps = apps;
    this.access = access;
    this.service = service;
    this.payments = payments;
    this.audit = audit;
    this.notes = notes;
  }

  public List<DisputeResponse> list() {
    return (me.is(Role.ADMIN) ? disputes.findAll() : disputes.findAllByRaisedBy(me.id()))
        .stream().map(mapper::map).toList();
  }

  public void open(long id, String text) {
    var a = apps.lock(id);
    access.participant(a.participantId);
    var p = service.payment(id);
    state(
        p.status == WorkerPaymentStatus.PAID || p.status == WorkerPaymentStatus.PENDING,
        "Payment cannot be disputed");
    var d = new PaymentDispute();
    d.raisedBy = me.id();
    d.description = text;
    d.workerPaymentId = p.id;
    disputes.save(d);
    p.status = WorkerPaymentStatus.DISPUTED;
  }

  public void resolve(long id, ResolveDisputeRequest r) {
    var d = disputes.lock(id);
    state(d.status == DisputeStatus.OPEN, "Already resolved");
    check(r.outcome() != WorkerPaymentStatus.DISPUTED, "Invalid outcome");
    var p = payments.lock(d.workerPaymentId);
    p.status = r.outcome();
    d.status = DisputeStatus.RESOLVED;
    d.resolvedAt = Instant.now();
    var decision = new DisputeDecision();
    decision.adminId = me.id();
    decision.disputeId = id;
    decision.outcome = r.outcome();
    decision.note = r.note();
    decisions.save(decision);
    audit.record("dispute", id, r.outcome().name());
    notes.notify(d.raisedBy, NotificationType.DISPUTE, "Complaint resolved: " + r.outcome());
  }
}
