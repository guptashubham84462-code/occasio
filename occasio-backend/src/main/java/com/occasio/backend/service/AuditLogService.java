package com.occasio.backend.service;

import com.occasio.backend.dto.admin.AuditLogResponse;
import com.occasio.backend.entity.AuditLog;
import com.occasio.backend.repository.AuditLogRepository;
import com.occasio.backend.security.CurrentUserProvider;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class AuditLogService {
  private final AuditLogRepository logs;
  private final CurrentUserProvider me;

  public AuditLogService(AuditLogRepository logs, CurrentUserProvider me) {
    this.logs = logs;
    this.me = me;
  }

  public void record(String resource, long id, String decision) {
    var l = new AuditLog();
    l.actorId = me.id();
    l.action = decision;
    l.resourceId = id;
    l.resourceType = resource;
    l.description = "Admin " + l.actorId + " updated " + resource + " " + id + " to " + decision;
    logs.save(l);
  }

  public List<AuditLogResponse> list() {
    return logs.findAll(org.springframework.data.domain.Sort.by("id").descending()).stream()
        .map(l -> new AuditLogResponse(l.createdAt, l.description))
        .toList();
  }
}
