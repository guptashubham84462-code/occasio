package com.occasio.backend.security;

import static org.junit.jupiter.api.Assertions.*;

import com.occasio.backend.enums.Role;
import com.occasio.backend.integration.DatabaseSupport;
import java.util.Map;
import org.junit.jupiter.api.Test;

public class AuthorizationTest extends DatabaseSupport {
  @Test
  void rolesAndSuspension() throws Exception {
    var user = actor(Role.PARTICIPANT);
    api(null, "/participant/profile", null, 401);
    api(user, "/admin/users", null, 403);
    api(user, "/organizer/events", null, 403);
    api(
        actor(Role.ADMIN),
        "/admin/users/" + user.id() + "/status",
        Map.of("status", "SUSPENDED"),
        204);
    api(user, "/participant/profile", null, 401);
  }
}
