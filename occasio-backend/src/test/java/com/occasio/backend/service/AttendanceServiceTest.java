package com.occasio.backend.service;

import static org.junit.jupiter.api.Assertions.*;

import java.time.Instant;
import org.junit.jupiter.api.Test;

public class AttendanceServiceTest {
  @Test
  void windowBoundaries() {
    var start = Instant.now();
    var end = start.plusSeconds(60);
    assertTrue(AttendanceService.inside(start, start, end));
    assertTrue(AttendanceService.inside(end, start, end));
    assertFalse(AttendanceService.inside(end.plusNanos(1), start, end));
    assertFalse(AttendanceService.inside(start.minusNanos(1), start, end));
    assertFalse(AttendanceService.inside(start, null, end));
  }
}
