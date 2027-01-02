package com.occasio.backend.repository;

import com.occasio.backend.entity.AuditLog;

public interface AuditLogRepository extends LockedRepository<AuditLog> {
  java.util.List<AuditLog> findTop10ByOrderByIdDesc();
}
