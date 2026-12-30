package com.occasio.backend.service;

import com.occasio.backend.dto.attendance.ScanLogResponse;
import com.occasio.backend.dto.attendance.ScanRequest;
import com.occasio.backend.dto.attendance.ScanResponse;
import com.occasio.backend.entity.AttendanceScanLog;
import com.occasio.backend.enums.ApplicationStatus;
import com.occasio.backend.enums.BookingStatus;
import com.occasio.backend.enums.EventStatus;
import com.occasio.backend.enums.ScanResult;
import com.occasio.backend.enums.TicketStatus;
import com.occasio.backend.enums.WorkPassStatus;
import com.occasio.backend.exception.ConflictException;
import com.occasio.backend.repository.AttendanceScanLogRepository;
import com.occasio.backend.repository.BookingItemRepository;
import com.occasio.backend.repository.BookingRepository;
import com.occasio.backend.repository.EnjoyEventDetailsRepository;
import com.occasio.backend.repository.EventRepository;
import com.occasio.backend.repository.TicketRepository;
import com.occasio.backend.repository.WorkApplicationRepository;
import com.occasio.backend.repository.WorkPassRepository;
import com.occasio.backend.security.CurrentUserProvider;
import com.occasio.backend.security.ResourceAuthorizationService;
import com.occasio.backend.util.SecureTokenGenerator;
import java.time.Instant;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class ScanService {
  private final ResourceAuthorizationService access;
  private final CurrentUserProvider me;
  private final AttendanceScanLogRepository logs;
  private final TicketRepository tickets;
  private final BookingItemRepository items;
  private final BookingRepository bookings;
  private final EventRepository events;
  private final EnjoyEventDetailsRepository enjoy;
  private final WorkPassRepository passes;
  private final WorkApplicationRepository apps;
  private final AttendanceService attendance;

  public ScanService(
      ResourceAuthorizationService access,
      CurrentUserProvider me,
      AttendanceScanLogRepository logs,
      TicketRepository tickets,
      BookingItemRepository items,
      BookingRepository bookings,
      EventRepository events,
      EnjoyEventDetailsRepository enjoy,
      WorkPassRepository passes,
      WorkApplicationRepository apps,
      AttendanceService attendance) {
    this.access = access;
    this.me = me;
    this.logs = logs;
    this.tickets = tickets;
    this.items = items;
    this.bookings = bookings;
    this.events = events;
    this.enjoy = enjoy;
    this.passes = passes;
    this.apps = apps;
    this.attendance = attendance;
  }

  public List<ScanLogResponse> list() {
    return logs.findAllByOrganizerIdOrderByIdDesc(access.organizer().id).stream()
        .map(l -> new ScanLogResponse(l.createdAt, l.reasonCode))
        .toList();
  }

  // Commit rejected scans to the log without accepting the credential.
  @Transactional(noRollbackFor = ConflictException.class)
  public ScanResponse scan(ScanRequest r) {
    var log = new AttendanceScanLog();
    log.actorId = me.id();
    log.organizerId = access.organizer().id;
    log.manualReason = r.manualReason();
    String hash = SecureTokenGenerator.hash(r.code());
    String message = null;
    var ticket = tickets.findByCredentialHash(hash).orElse(null);
    if (ticket != null) {
      var b = bookings.lock(items.require(ticket.bookingItemId).bookingId);
      var e = events.lock(b.eventId);
      if (e.organizerId.equals(log.organizerId)) {
        log.eventId = e.id;
        log.ticketId = ticket.id;
        var d = enjoy.require(e.id);
        Instant now = Instant.now();
        if (e.status == EventStatus.APPROVED
            && b.status == BookingStatus.CONFIRMED
            && ticket.status == TicketStatus.ISSUED
            && AttendanceService.inside(now, d.entryOpensAt, d.entryClosesAt)) {
          ticket.status = TicketStatus.USED;
          ticket.usedAt = now;
          ticket.credentialCiphertext = null;
          message = "Ticket admitted";
        }
      }
    } else {
      var p = passes.findByCredentialHash(hash).orElse(null);
      if (p != null) {
        var a = apps.lock(p.applicationId);
        var e = events.lock(a.eventId);
        if (e.organizerId.equals(log.organizerId)) {
          log.eventId = e.id;
          log.workPassId = p.id;
          if (e.status == EventStatus.APPROVED
              && a.status == ApplicationStatus.ACCEPTED
              && p.status == WorkPassStatus.ACTIVE) message = attendance.scan(a, Instant.now());
        }
      }
    }
    log.result = message == null ? ScanResult.REJECTED : ScanResult.ACCEPTED;
    log.reasonCode = message == null ? "Invalid, used or outside entry window" : message;
    logs.save(log);
    if (message == null) throw new ConflictException(log.reasonCode);
    return new ScanResponse(message);
  }
}
