package com.occasio.backend.service;

import static com.occasio.backend.exception.BusinessException.check;
import static com.occasio.backend.exception.BusinessException.state;

import com.occasio.backend.dto.event.EventReviewRequest;
import com.occasio.backend.enums.EventStatus;
import com.occasio.backend.enums.EventType;
import com.occasio.backend.enums.NotificationType;
import com.occasio.backend.repository.EventRepository;
import com.occasio.backend.repository.OrganizerProfileRepository;
import com.occasio.backend.security.CurrentUserProvider;
import com.occasio.backend.security.ResourceAuthorizationService;
import java.time.Instant;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class EventApprovalService {
  private final EventRepository events;
  private final ResourceAuthorizationService access;
  private final CurrentUserProvider me;
  private final CreditService credits;
  private final AuditLogService audit;
  private final NotificationService notes;
  private final OrganizerProfileRepository profiles;
  private final BookingService bookings;
  private final WorkApplicationService applications;

  public EventApprovalService(
      EventRepository events,
      ResourceAuthorizationService access,
      CurrentUserProvider me,
      CreditService credits,
      AuditLogService audit,
      NotificationService notes,
      OrganizerProfileRepository profiles,
      BookingService bookings,
      WorkApplicationService applications) {
    this.events = events;
    this.access = access;
    this.me = me;
    this.credits = credits;
    this.audit = audit;
    this.notes = notes;
    this.profiles = profiles;
    this.bookings = bookings;
    this.applications = applications;
  }

  public void submit(long id) {
    var e = events.lock(id);
    access.owner(e);
    state(e.status == EventStatus.DRAFT || e.status == EventStatus.REJECTED, "Cannot submit");
    check(EventService.start(e).isAfter(Instant.now()), "Future event required");
    credits.reserve(e);
    e.status = EventStatus.PENDING_APPROVAL;
  }

  public void review(long id, EventReviewRequest r) {
    var e = events.lock(id);
    state(e.status == EventStatus.PENDING_APPROVAL, "Review unavailable");
    boolean approve = r.decision() == EventStatus.APPROVED;
    check(
        approve || r.decision() == EventStatus.REJECTED && r.note() != null && !r.note().isBlank(),
        "Valid decision and rejection note required");
    if (approve) check(EventService.start(e).isAfter(Instant.now()), "Event has started");
    credits.settle(e, approve, me.id());
    e.status = r.decision();
    e.note = r.note();
    e.reviewedBy = me.id();
    e.reviewedAt = Instant.now();
    audit.record("event", id, e.status.name());
    notes.notify(
        profiles.require(e.organizerId).userId, NotificationType.EVENT, e.title + ": " + e.status);
  }

  public void cancel(long id, String reason) {
    var e = events.lock(id);
    access.owner(e);
    state(
        e.status == EventStatus.APPROVED || e.status == EventStatus.PENDING_APPROVAL,
        "Cannot cancel");
    if (e.status == EventStatus.PENDING_APPROVAL) credits.settle(e, false, me.id());
    e.status = EventStatus.CANCELLED;
    e.note = reason;
    if (e.type == EventType.ENJOY) bookings.cancelEvent(id);
    else applications.cancelEvent(id);
  }
}
