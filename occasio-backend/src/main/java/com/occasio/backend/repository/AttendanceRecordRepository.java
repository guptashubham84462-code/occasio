package com.occasio.backend.repository;

import com.occasio.backend.entity.AttendanceRecord;
import com.occasio.backend.enums.AttendanceStatus;
import java.util.List;

public interface AttendanceRecordRepository extends LockedRepository<AttendanceRecord> {
  List<AttendanceRecord> findAllByApplicationId(Long applicationId);

  List<AttendanceRecord> findAllByStatus(AttendanceStatus status);
}
