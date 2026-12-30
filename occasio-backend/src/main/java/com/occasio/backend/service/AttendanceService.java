package com.occasio.backend.service;

import com.occasio.backend.dto.attendance.AttendanceResponse;
import com.occasio.backend.entity.WorkApplication;
import com.occasio.backend.enums.AttendanceStatus;
import com.occasio.backend.enums.WorkPassStatus;
import com.occasio.backend.mapper.AttendanceMapper;
import com.occasio.backend.repository.AttendanceRecordRepository;
import com.occasio.backend.repository.WorkPayEventDetailsRepository;
import java.time.Instant;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class AttendanceService {
  private final WorkApplicationService apps;
  private final AttendanceRecordRepository records;
  private final AttendanceMapper mapper;
  private final WorkPassService passes;
  private final WorkPayEventDetailsRepository work;

  public AttendanceService(
      WorkApplicationService apps,
      AttendanceRecordRepository records,
      AttendanceMapper mapper,
      WorkPassService passes,
      WorkPayEventDetailsRepository work) {
    this.apps = apps;
    this.records = records;
    this.mapper = mapper;
    this.passes = passes;
    this.work = work;
  }

  public List<AttendanceResponse> list() {
    return apps.visible().stream()
        .flatMap(a -> records.findAllByApplicationId(a.id).stream().map(t -> mapper.map(a, t)))
        .toList();
  }

  public static boolean inside(Instant now, Instant from, Instant until) {
    return from != null && until != null && !now.isBefore(from) && !now.isAfter(until);
  }

  public String scan(WorkApplication a, Instant now) {
    var t = records.findAllByApplicationId(a.id).getFirst();
    var w = work.require(a.eventId);
    if (t.status == AttendanceStatus.NOT_CHECKED_IN
        && inside(now, w.checkInOpensAt, w.checkInClosesAt)) {
      t.checkInAt = now;
      t.status = AttendanceStatus.CHECKED_IN;
      return "Checked in";
    }
    if (t.status == AttendanceStatus.CHECKED_IN
        && inside(now, w.checkOutOpensAt, w.checkOutClosesAt)) {
      t.checkOutAt = now;
      t.status = AttendanceStatus.COMPLETED;
      passes.close(a.id, WorkPassStatus.COMPLETED);
      return "Checked out";
    }
    return null;
  }
}
