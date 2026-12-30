package com.occasio.backend.integration;

import static org.junit.jupiter.api.Assertions.*;

import com.occasio.backend.enums.EventType;
import com.occasio.backend.enums.Role;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

public class BookingConcurrencyTest extends DatabaseSupport {
  @Test
  void onlyOneLastSeat() throws Exception {
    long id = approved(actor(Role.ORGANIZER), EventType.ENJOY, 1, 0);
    var start = new java.util.concurrent.CountDownLatch(1);
    try (var pool = java.util.concurrent.Executors.newFixedThreadPool(2)) {
      var jobs = new ArrayList<java.util.concurrent.Future<Integer>>();
      for (int i = 0; i < 2; i++) {
        var user = actor(Role.PARTICIPANT);
        jobs.add(
            pool.submit(
                () -> {
                  start.await();
                  return mvc.perform(
                          request(
                              user, "/participant/bookings", Map.of("eventId", id, "quantity", 1)))
                      .andReturn()
                      .getResponse()
                      .getStatus();
                }));
      }
      start.countDown();
      var statuses = new ArrayList<Integer>();
      for (var job : jobs) statuses.add(job.get());
      Collections.sort(statuses);
      assertEquals(List.of(200, 409), statuses);
    }
  }
}
