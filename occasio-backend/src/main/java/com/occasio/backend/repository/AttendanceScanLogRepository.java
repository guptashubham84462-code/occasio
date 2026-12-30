package com.occasio.backend.repository;

import com.occasio.backend.entity.AttendanceScanLog;
import java.util.List;

public interface AttendanceScanLogRepository extends LockedRepository<AttendanceScanLog> {
  List<AttendanceScanLog> findAllByOrganizerId(Long organizerId);

  List<AttendanceScanLog> findAllByEventId(Long eventId);

  List<AttendanceScanLog> findAllByOrganizerIdOrderByIdDesc(long owner);
}
