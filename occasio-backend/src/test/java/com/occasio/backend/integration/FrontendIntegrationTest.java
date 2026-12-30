package com.occasio.backend.integration;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.options;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import com.occasio.backend.enums.Role;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class FrontendIntegrationTest extends DatabaseSupport {
  @Test
  void hostedFrontendCanReadPublicAndUnauthorizedResponses() throws Exception {
    String origin = "https://occasio-frontend.onrender.com";
    for (String path : List.of("/events", "/auth/me")) {
      mvc.perform(options("/api" + path).contextPath("/api")
              .header("Origin", origin)
              .header("Access-Control-Request-Method", "GET")
              .header("Access-Control-Request-Headers", "authorization,content-type"))
          .andExpect(status().isOk())
          .andExpect(header().string("Access-Control-Allow-Origin", origin))
          .andExpect(header().string("Access-Control-Allow-Credentials", "true"));
      mvc.perform(get("/api" + path).contextPath("/api").header("Origin", origin))
          .andExpect(status().is(path.equals("/events") ? 200 : 401))
          .andExpect(header().string("Access-Control-Allow-Origin", origin))
          .andExpect(header().string("Access-Control-Allow-Credentials", "true"));
      mvc.perform(get("/api" + path).contextPath("/api").header("Origin", origin + ".invalid"))
          .andExpect(status().isForbidden())
          .andExpect(header().doesNotExist("Access-Control-Allow-Origin"));
    }
  }

  @Test
  void dashboardRequestsUseRoleScopedCollections() throws Exception {
    var routes = Map.of(
        Role.PARTICIPANT, List.of("bookings", "applications", "attendance", "payments", "complaints"),
        Role.ORGANIZER, List.of("events", "applications", "attendance", "payments", "scan-log"),
        Role.ADMIN, List.of("users", "organizers", "events", "applications", "bookings",
            "payments", "complaints", "credits", "audit-log"));
    for (var role : Role.values()) {
      var viewer = actor(role);
      var root = "/" + role.name().toLowerCase(java.util.Locale.ROOT) + "/";
      for (String path : routes.get(role)) {
        assertTrue(api(viewer, root + path, null, 200).isArray(), root + path);
      }
      if (role != Role.ADMIN) {
        assertTrue(api(viewer, root + "profile", null, 200).has("email"));
      }
      if (role == Role.ORGANIZER) {
        assertTrue(api(viewer, root + "credits", null, 200).path("ledger").isArray());
      }
      assertTrue(api(viewer, "/notifications", null, 200).isArray());
      assertFalse(api(viewer, "/capabilities", null, 200).required("payments").asBoolean());
      api(viewer, "/auth/logout", Map.of(), 204);
      api(viewer, "/auth/me", null, 401);
    }
  }

  @Test
  void preflightAllowsFrontendAndBlocksUntrustedOrigins() throws Exception {
    mvc.perform(options("/auth/register")
            .header("Origin", "http://localhost:5500")
            .header("Access-Control-Request-Method", "POST")
            .header("Access-Control-Request-Headers", "Content-Type,Authorization"))
        .andExpect(status().isOk())
        .andExpect(header().string("Access-Control-Allow-Origin", "http://localhost:5500"));
    mvc.perform(options("/auth/register")
            .header("Origin", "https://untrusted.invalid")
            .header("Access-Control-Request-Method", "POST"))
        .andExpect(status().isForbidden());
  }
}
