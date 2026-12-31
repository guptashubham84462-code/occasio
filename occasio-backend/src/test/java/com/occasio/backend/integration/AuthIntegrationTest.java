package com.occasio.backend.integration;

import static org.junit.jupiter.api.Assertions.*;

import com.occasio.backend.dto.auth.LoginRequest;
import com.occasio.backend.dto.auth.RegisterRequest;
import com.occasio.backend.dto.auth.ResetPasswordRequest;
import com.occasio.backend.dto.auth.VerifyOtpRequest;
import com.occasio.backend.enums.Role;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;

public class AuthIntegrationTest extends DatabaseSupport {
  @Test
  void verifiesOnceRotatesAndRevokesFamily() throws Exception {
    String email = UUID.randomUUID() + "@example.org";
    String password = UUID.randomUUID().toString();
    var login = Map.of("email", email, "password", password);
    api(
        null,
        "/auth/register",
        Map.of(
            "email",
            email,
            "password",
            password,
            "role",
            "PARTICIPANT",
            "name",
            "Integration",
            "phone",
            Long.toString(System.nanoTime())),
        201);
    assertEquals("EMAIL_NOT_VERIFIED", api(null, "/auth/login", login, 403).path("code").asText());
    var capture = org.mockito.ArgumentCaptor.forClass(String.class);
    org.mockito.Mockito.verify(mail)
        .send(
            org.mockito.ArgumentMatchers.eq(email),
            org.mockito.ArgumentMatchers.anyString(),
            capture.capture());
    String otp = capture.getValue().split(" ")[3].substring(0, 6);
    var verify = Map.of("email", email, "otp", otp);
    api(
        null,
        "/auth/verify-otp",
        Map.of("email", email, "otp", otp.equals("000000") ? "111111" : "000000"),
        400);
    assertEquals(
        1,
        db.queryForObject(
            "select attempts from otp_verifications v join users u on u.id=v.user_id where"
                + " u.email=?",
            Integer.class,
            email));
    api(null, "/auth/resend-otp", Map.of("email", email), 429);
    org.mockito.Mockito.verify(mail, org.mockito.Mockito.times(1))
        .send(org.mockito.ArgumentMatchers.eq(email), org.mockito.ArgumentMatchers.anyString(),
            org.mockito.ArgumentMatchers.anyString());
    var auth = api(null, "/auth/verify-otp", verify, 200);
    api(null, "/auth/verify-otp", verify, 400);
    var refresh = Map.of("refreshToken", auth.path("refreshToken").asText());
    var rotated = api(null, "/auth/refresh", refresh, 200);
    var actor = new Actor(0, rotated.path("token").asText(), 0);
    api(actor, "/auth/me", null, 200);
    api(null, "/auth/refresh", refresh, 401);
    api(actor, "/auth/me", null, 401);
  }

  @Test
  void pendingSignupPreservesIdentityAndResendsOnlyOnRequest() throws Exception {
    String email = UUID.randomUUID() + "@example.org";
    String password = UUID.randomUUID().toString();
    String phone = Long.toString(System.nanoTime());
    var signup = new RegisterRequest("Original", email, phone, password, Role.PARTICIPANT);
    api(null, "/auth/register", signup, 201);
    assertEquals("EMAIL_NOT_VERIFIED",
        api(null, "/auth/register", signup, 403).path("code").asText());
    var other = new RegisterRequest("Other", UUID.randomUUID() + "@example.org",
        phone, password, Role.PARTICIPANT);
    var conflict = api(null, "/auth/register", other, 409).path("message").asText();
    assertTrue(conflict.contains("phone"));
    var changed = new RegisterRequest("Changed", email.toUpperCase(java.util.Locale.ROOT),
        Long.toString(System.nanoTime()), UUID.randomUUID().toString(), Role.ORGANIZER);
    assertEquals(conflict, api(null, "/auth/register", changed, 409).path("message").asText());
    assertEquals(0, db.queryForObject("select count(*) from users where email=?",
        Integer.class, other.email()));
    assertEquals(1, db.queryForObject("select count(*) from users where email=? and phone=?"
        + " and role='PARTICIPANT' and email_verified=false", Integer.class, email, phone));
    api(null, "/auth/resend-otp", Map.of("email", email), 429);
    assertEquals(1, db.update("update otp_verifications set created_at=utc_timestamp() - interval 2 minute"
        + " where user_id=(select id from users where email=?)", email));
    api(null, "/auth/resend-otp", Map.of("email", email), 200);
    assertEquals(1, db.queryForObject("select count(*) from otp_verifications where consumed_at is null"
        + " and user_id=(select id from users where email=?)", Integer.class, email));
    var bodies = org.mockito.ArgumentCaptor.forClass(String.class);
    org.mockito.Mockito.verify(mail, org.mockito.Mockito.times(2)).send(
        org.mockito.ArgumentMatchers.eq(email), org.mockito.ArgumentMatchers.anyString(), bodies.capture());
    String latest = bodies.getValue().split(" ")[3].substring(0, 6);
    api(null, "/auth/verify-otp", Map.of("email", email, "otp", latest), 200);
    api(null, "/auth/register", signup, 409);
  }

  @Test
  void failedSmtpSubmissionRollsBackRegistration() throws Exception {
    String email = UUID.randomUUID() + "@example.org";
    var registration = new RegisterRequest("Integration", email, Long.toString(System.nanoTime()),
        UUID.randomUUID().toString(), Role.PARTICIPANT);
    org.mockito.Mockito.doThrow(new com.occasio.backend.exception.BusinessException(
        503, com.occasio.backend.exception.ErrorCode.EMAIL_DELIVERY_FAILED, "Unavailable"))
        .when(mail).send(org.mockito.ArgumentMatchers.eq(email),
            org.mockito.ArgumentMatchers.anyString(), org.mockito.ArgumentMatchers.anyString());
    assertEquals("EMAIL_DELIVERY_FAILED",
        api(null, "/auth/register", registration, 503).path("code").asText());
    assertEquals(0, db.queryForObject("select count(*) from users where email=?", Integer.class, email));
  }

  @Test
  void passwordResetRevokesExistingAccess() throws Exception {
    var u = actor(Role.PARTICIPANT);
    String email = users.require(u.id()).email;
    api(null, "/auth/forgot-password", Map.of("email", email), 200);
    var capture = org.mockito.ArgumentCaptor.forClass(String.class);
    org.mockito.Mockito.verify(mail)
        .send(
            org.mockito.ArgumentMatchers.eq(email),
            org.mockito.ArgumentMatchers.anyString(),
            capture.capture());
    String password = UUID.randomUUID().toString();
    var reset =
        new ResetPasswordRequest(email, capture.getValue().split(" ")[3].substring(0, 6), password);
    api(null, "/auth/reset-password", reset, 200);
    api(u, "/auth/me", null, 401);
    api(null, "/auth/reset-password", reset, 400);
    api(null, "/auth/login", new LoginRequest(email, password), 200);
    api(null, "/auth/admin/login", new LoginRequest(email, password), 401);
  }

  @Test
  void organizerNeedsAdminReview() throws Exception {
    String email = UUID.randomUUID() + "@example.org";
    var r =
        new RegisterRequest(
            "Organization",
            email,
            Long.toString(System.nanoTime()),
            UUID.randomUUID().toString(),
            Role.ORGANIZER);
    api(null, "/auth/register", r, 201);
    var capture = org.mockito.ArgumentCaptor.forClass(String.class);
    org.mockito.Mockito.verify(mail)
        .send(
            org.mockito.ArgumentMatchers.eq(email),
            org.mockito.ArgumentMatchers.anyString(),
            capture.capture());
    var login =
        api(
            null,
            "/auth/verify-otp",
            new VerifyOtpRequest(email, capture.getValue().split(" ")[3].substring(0, 6)),
            200);
    var org = new Actor(0, login.path("token").asText(), 0);
    var account = api(org, "/auth/me", null, 200);
    long id = profiles.findByUserId(account.path("id").asLong()).id;
    assertEquals("PENDING", account.path("verificationStatus").asText());
    api(
        actor(Role.ADMIN),
        "/admin/organizers/" + id + "/verification",
        Map.of("decision", "VERIFIED"),
        204);
    assertEquals("VERIFIED", api(org, "/auth/me", null, 200).path("verificationStatus").asText());
    api(org, "/notifications/read", Map.of(), 204);
    assertTrue(api(org, "/notifications", null, 200).at("/0/read").asBoolean());
  }
}
