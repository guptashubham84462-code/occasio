package com.occasio.backend.integration;

import static org.junit.jupiter.api.Assertions.*;

import com.occasio.backend.enums.Role;
import org.junit.jupiter.api.Test;

class OverviewTest extends DatabaseSupport {
  @Test
  void overviewIsBoundedAndAdminOnly() throws Exception {
    String path = "/admin/overview";
    api(null, path, null, 401);
    api(actor(Role.PARTICIPANT), path, null, 403);
    api(actor(Role.ORGANIZER), path, null, 403);
    var result = api(actor(Role.ADMIN), path, null, 200);
    assertTrue(result.path("users").asLong() >= 3);
    assertTrue(result.path("auditLog").isArray());
    assertTrue(result.path("auditLog").size() <= 10);
  }
}
