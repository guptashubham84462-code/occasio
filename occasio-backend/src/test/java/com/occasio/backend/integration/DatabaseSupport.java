package com.occasio.backend.integration;

import static org.junit.jupiter.api.Assertions.*;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.occasio.backend.dto.event.CreateEventRequest;
import com.occasio.backend.entity.OrganizerProfile;
import com.occasio.backend.entity.User;
import com.occasio.backend.enums.EventType;
import com.occasio.backend.enums.Role;
import com.occasio.backend.enums.VerificationStatus;
import com.occasio.backend.integration.mail.EmailClient;
import com.occasio.backend.repository.OrganizerProfileRepository;
import com.occasio.backend.repository.UserRepository;
import com.occasio.backend.service.EventService;
import com.occasio.backend.service.RefreshTokenService;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.Map;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders;

@org.springframework.boot.test.context.SpringBootTest
@org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc
@org.springframework.test.context.ActiveProfiles("test")
public abstract class DatabaseSupport {
  @org.springframework.test.context.DynamicPropertySource
  static void database(org.springframework.test.context.DynamicPropertyRegistry registry) {
    for (String property : java.util.List.of("jwt-secret-base64", "qr-encryption-key-base64", "otp-pepper")) {
      String value = java.util.Base64.getEncoder().encodeToString(
          com.occasio.backend.util.SecureTokenGenerator.bytes(32));
      registry.add("app.security." + property, () -> value);
    }
    if (System.getenv("TEST_DB_PASSWORD") == null && System.getenv("TEST_DB_URL") == null) {
      var mysql = new org.testcontainers.containers.MySQLContainer<>("mysql:8.4");
      mysql.start();
      registry.add("spring.datasource.url", mysql::getJdbcUrl);
      registry.add("spring.datasource.username", mysql::getUsername);
      registry.add("spring.datasource.password", mysql::getPassword);
    }
  }

  @Autowired protected MockMvc mvc;
  @Autowired protected ObjectMapper json;
  @Autowired protected JdbcTemplate db;
  @Autowired protected UserRepository users;
  @Autowired protected RefreshTokenService sessions;
  @Autowired protected OrganizerProfileRepository profiles;
  @org.springframework.test.context.bean.override.mockito.MockitoBean protected EmailClient mail;

  protected static String decodeQr(String image, String expected) throws Exception {
    String prefix = "data:image/png;base64,";
    assertTrue(image.startsWith(prefix));
    byte[] png = java.util.Base64.getDecoder().decode(image.substring(prefix.length()));
    var pixels = javax.imageio.ImageIO.read(new java.io.ByteArrayInputStream(png));
    var luminance = new com.google.zxing.client.j2se.BufferedImageLuminanceSource(pixels);
    var bitmap = new com.google.zxing.BinaryBitmap(
        new com.google.zxing.common.HybridBinarizer(luminance));
    String decoded = new com.google.zxing.qrcode.QRCodeReader().decode(bitmap).getText();
    assertTrue(expected.equals(decoded), "QR payload must match the credential");
    return decoded;
  }

  protected record Actor(long id, String token, long profile) {}

  protected Actor actor(Role role) {
    var u = new User();
    u.name = role.name();
    u.email = UUID.randomUUID() + "@example.org";
    u.role = role;
    u.emailVerified = true;
    u.passwordHash = "!";
    users.save(u);
    long profile = 0;
    if (role == Role.ORGANIZER) {
      var p = new OrganizerProfile();
      p.userId = u.id;
      p.organizerName = u.name;
      p.verificationStatus = VerificationStatus.VERIFIED;
      p.creditBalance = 1;
      profile = profiles.save(p).id;
    }
    return new Actor(u.id, sessions.start(u, UUID.randomUUID().toString()).token(), profile);
  }

  protected MockHttpServletRequestBuilder request(Actor actor, String path, Object body)
      throws Exception {
    var req =
        body == null
            ? MockMvcRequestBuilders.get(path)
            : MockMvcRequestBuilders.post(path)
                .contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsBytes(body));
    if (actor != null) req.header("Authorization", "Bearer " + actor.token());
    return req;
  }

  protected JsonNode api(Actor actor, String path, Object body, int status) throws Exception {
    var res = mvc.perform(request(actor, path, body)).andReturn().getResponse();
    org.junit.jupiter.api.Assertions.assertEquals(status, res.getStatus(), path);
    return json.readTree(res.getContentAsByteArray());
  }

  protected long event(Actor org, EventType type, int capacity, int price) throws Exception {
    var r =
        new CreateEventRequest(
            type,
            "Integration event",
            "Music",
            LocalDate.now(EventService.INDIA).plusDays(1),
            LocalTime.NOON,
            BigDecimal.ONE,
            "Venue",
            "City",
            capacity,
            BigDecimal.valueOf(price),
            "Description",
            null,
            null);
    return api(org, "/organizer/events", r, 200).path("id").asLong();
  }

  protected long approved(Actor org, EventType type, int capacity, int price) throws Exception {
    long id = event(org, type, capacity, price);
    api(org, "/organizer/events/" + id + "/submit", Map.of(), 204);
    api(actor(Role.ADMIN), "/admin/events/" + id + "/review", Map.of("decision", "APPROVED"), 204);
    return id;
  }

  protected long accepted(Actor org, Actor user) throws Exception {
    long id = approved(org, EventType.WORK, 1, 500);
    api(user, "/participant/applications", Map.of("eventId", id, "skills", "Hospitality"), 204);
    long app = api(user, "/participant/applications", null, 200).get(0).path("id").asLong();
    api(org, "/organizer/applications/" + app + "/decision", Map.of("decision", "ACCEPTED"), 204);
    return app;
  }
}
