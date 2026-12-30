package com.occasio.backend.controller;

import com.occasio.backend.dto.attendance.AttendanceResponse;
import com.occasio.backend.dto.attendance.ScanLogResponse;
import com.occasio.backend.dto.attendance.ScanRequest;
import com.occasio.backend.dto.attendance.ScanResponse;
import com.occasio.backend.service.AttendanceService;
import com.occasio.backend.service.ScanService;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class AttendanceController {
  private final AttendanceService attendance;
  private final ScanService scans;

  public AttendanceController(AttendanceService attendance, ScanService scans) {
    this.attendance = attendance;
    this.scans = scans;
  }

  @GetMapping("/participant/attendance")
  public List<AttendanceResponse> mine() {
    return attendance.list();
  }

  @GetMapping("/organizer/attendance")
  public List<AttendanceResponse> team() {
    return attendance.list();
  }

  @PostMapping("/organizer/scan")
  public ScanResponse scan(@Valid @RequestBody ScanRequest r) {
    return scans.scan(r);
  }

  @GetMapping("/organizer/scan-log")
  public List<ScanLogResponse> logs() {
    return scans.list();
  }
}
