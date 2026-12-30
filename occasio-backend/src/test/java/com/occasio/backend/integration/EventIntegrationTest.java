package com.occasio.backend.integration;

import static org.junit.jupiter.api.Assertions.*;

import com.occasio.backend.dto.booking.BookingRequest;
import com.occasio.backend.dto.event.CreateEventRequest;
import com.occasio.backend.dto.event.TicketCategoryRequest;
import com.occasio.backend.enums.EventType;
import com.occasio.backend.enums.Role;
import com.occasio.backend.service.EventService;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;

public class EventIntegrationTest extends DatabaseSupport {
  @Test
  void ticketValidationAndEntryWindow() throws Exception {
    var org = actor(Role.ORGANIZER);
    var user = actor(Role.PARTICIPANT);
    long event = approved(org, EventType.ENJOY, 2, 0);
    var booking = api(user, "/participant/bookings", Map.of("eventId", event, "quantity", 2), 200);
    var first = booking.at("/tickets/0");
    var second = booking.at("/tickets/1");
    var valid = Map.of("code", decodeQr(first.path("qrImage").asText(), first.path("code").asText()));
    var expired = Map.of("code", decodeQr(second.path("qrImage").asText(), second.path("code").asText()));
    String path = "/organizer/scan";
    api(null, path, valid, 401);
    api(user, path, valid, 403);
    api(org, path, Map.of("code", " "), 400);
    api(org, path, Map.of("code", "x".repeat(129)), 400);
    api(org, path, valid, 409); // Gate has not opened yet.
    db.update(
        "update enjoy_event_details set entry_opens_at=utc_timestamp()-interval 2 hour,"
            + " entry_closes_at=utc_timestamp()+interval 1 hour where event_id=?", event);
    api(org, path, Map.of("code", UUID.randomUUID().toString()), 409);
    api(org, path, valid, 200);
    long id = first.required("id").asLong();
    String used = "select used_at from tickets where id=? and status='USED' and credential_ciphertext is null";
    var admitted = db.queryForObject(used, java.sql.Timestamp.class, id);
    assertNotNull(admitted);
    api(org, path, valid, 409);
    assertEquals(admitted, db.queryForObject(used, java.sql.Timestamp.class, id));
    db.update(
        "update enjoy_event_details set entry_closes_at=utc_timestamp()-interval 1 hour where event_id=?",
        event);
    api(org, path, expired, 409);
    assertEquals(1, db.queryForObject(
        "select count(*) from tickets where id=? and status='ISSUED' and used_at is null",
        Integer.class, second.required("id").asLong()));
    assertEquals(List.of("REJECTED", "ACCEPTED", "REJECTED", "REJECTED"),
        db.queryForList("select result from attendance_scan_logs where event_id=? order by id",
            String.class, event));
    assertEquals(5, api(org, "/organizer/scan-log", null, 200).size());
  }

  @Test
  void ownerAndReplay() throws Exception {
    var org = actor(Role.ORGANIZER);
    var other = actor(Role.ORGANIZER);
    long id = approved(org, EventType.ENJOY, 3, 0);
    api(other, "/organizer/events/" + id + "/cancel", Map.of("reason", "No"), 403);
    var user = actor(Role.PARTICIPANT);
    var b = api(user, "/participant/bookings", Map.of("eventId", id, "quantity", 2), 200);
    assertEquals(1, b.at("/event/seatsLeft").asInt());
    String code = b.at("/tickets/0/code").asText();
    assertNotEquals(code, b.at("/tickets/1/code").asText());
    assertTrue(b.at("/tickets/0/qrImage").asText().startsWith("data:image/png"));
    db.update(
        "update enjoy_event_details set entry_opens_at=utc_timestamp()-interval 1 hour where"
            + " event_id=?",
        id);
    var scan = Map.of("code", decodeQr(b.at("/tickets/0/qrImage").asText(), code));
    api(other, "/organizer/scan", scan, 409);
    api(org, "/organizer/scan", scan, 200);
    api(org, "/organizer/scan", scan, 409);
    assertEquals(2, api(org, "/organizer/scan-log", null, 200).size());
  }

  @Test
  void categoryRetryAndCancellation() throws Exception {
    var org = actor(Role.ORGANIZER);
    var user = actor(Role.PARTICIPANT);
    var r =
        new CreateEventRequest(
            EventType.ENJOY,
            "Concert",
            "Music",
            LocalDate.now(EventService.INDIA).plusDays(2),
            LocalTime.NOON,
            null,
            "Venue",
            "City",
            3,
            BigDecimal.ZERO,
            "Event",
            "https://example.org/image",
            List.of(
                new TicketCategoryRequest(null, "Free", BigDecimal.ZERO, 1),
                new TicketCategoryRequest(null, "Premium", BigDecimal.TEN, 2)));
    var event = api(org, "/organizer/events", r, 200);
    long id = event.path("id").asLong();
    long category =
        event.path("ticketCategories").findValues("price").getFirst().asInt() == 0
            ? event.at("/ticketCategories/0/id").asLong()
            : event.at("/ticketCategories/1/id").asLong();
    api(org, "/organizer/events/" + id + "/submit", Map.of(), 204);
    api(actor(Role.ADMIN), "/admin/events/" + id + "/review", Map.of("decision", "APPROVED"), 204);
    var body = new BookingRequest(id, 1, category);
    String key = UUID.randomUUID().toString();
    for (int i = 0; i < 2; i++)
      assertEquals(
          200,
          mvc.perform(request(user, "/participant/bookings", body).header("Idempotency-Key", key))
              .andReturn()
              .getResponse()
              .getStatus());
    assertEquals(1, api(user, "/participant/bookings", null, 200).size());
    api(org, "/organizer/events/" + id + "/cancel", Map.of("reason", "Weather"), 204);
    var b = api(user, "/participant/bookings", null, 200).get(0);
    assertEquals("CANCELLED", b.path("status").asText());
    assertTrue(b.at("/tickets/0/code").isNull());
  }
}
