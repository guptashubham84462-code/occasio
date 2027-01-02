package com.occasio.backend.controller;

import com.occasio.backend.dto.admin.AuditLogResponse;
import com.occasio.backend.enums.DisputeStatus;
import com.occasio.backend.enums.EventStatus;
import com.occasio.backend.enums.VerificationStatus;
import com.occasio.backend.repository.*;
import java.util.List;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class AdminOverviewController {
  private final UserRepository users;
  private final OrganizerProfileRepository organizers;
  private final EventRepository events;
  private final PaymentDisputeRepository disputes;
  private final AuditLogRepository logs;

  public AdminOverviewController(UserRepository users, OrganizerProfileRepository organizers,
      EventRepository events, PaymentDisputeRepository disputes, AuditLogRepository logs) {
    this.users = users;
    this.organizers = organizers;
    this.events = events;
    this.disputes = disputes;
    this.logs = logs;
  }

  public record Overview(long users, long organizers, long events, long complaints,
                         List<AuditLogResponse> auditLog) {}

  @Transactional(readOnly = true)
  @GetMapping("/admin/overview")
  public Overview overview() {
    return new Overview(users.count(), organizers.countByVerificationStatus(VerificationStatus.PENDING),
        events.countByStatus(EventStatus.PENDING_APPROVAL), disputes.countByStatus(DisputeStatus.OPEN),
        logs.findTop10ByOrderByIdDesc().stream()
            .map(l -> new AuditLogResponse(l.createdAt, l.description)).toList());
  }
}
