package com.occasio.backend.integration;

import static org.junit.jupiter.api.Assertions.*;

import com.occasio.backend.enums.EventType;
import com.occasio.backend.enums.Role;
import java.util.Map;
import org.junit.jupiter.api.Test;

public class CreditIntegrationTest extends DatabaseSupport {
  @Test
  void holdsReleaseAndConsumeOnce() throws Exception {
    var org = actor(Role.ORGANIZER);
    var admin = actor(Role.ADMIN);
    long id = event(org, EventType.ENJOY, 10, 0);
    String submit = "/organizer/events/" + id + "/submit",
        review = "/admin/events/" + id + "/review";
    api(org, submit, Map.of(), 204);
    assertEquals(0, api(org, "/organizer/credits", null, 200).path("balance").asInt());
    api(admin, review, Map.of("decision", "REJECTED"), 400);
    api(admin, review, Map.of("decision", "REJECTED", "note", "Fix"), 204);
    assertEquals(1, api(org, "/organizer/credits", null, 200).path("balance").asInt());
    api(org, submit, Map.of(), 204);
    api(admin, review, Map.of("decision", "APPROVED"), 204);
    api(admin, review, Map.of("decision", "APPROVED"), 409);
    assertEquals(1, api(org, "/organizer/credits", null, 200).path("ledger").size());
  }
}
