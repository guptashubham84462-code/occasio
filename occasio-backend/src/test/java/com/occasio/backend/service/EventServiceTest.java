package com.occasio.backend.service;

import static org.junit.jupiter.api.Assertions.*;

import com.occasio.backend.entity.Event;
import com.occasio.backend.enums.EventStatus;
import com.occasio.backend.enums.EventType;
import com.occasio.backend.exception.ConflictException;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import org.junit.jupiter.api.Test;

public class EventServiceTest {
  @Test
  void localTimeAndType() {
    var e = new Event();
    e.eventDate = LocalDate.of(2030, 1, 1);
    e.eventTime = LocalTime.of(5, 30);
    e.status = EventStatus.APPROVED;
    e.type = EventType.WORK;
    assertEquals(Instant.parse("2030-01-01T00:00:00Z"), EventService.start(e));
    assertThrows(ConflictException.class, () -> EventService.open(e, EventType.ENJOY));
  }
}
