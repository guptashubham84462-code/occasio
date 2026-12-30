package com.occasio.backend.integration;

import static org.junit.jupiter.api.Assertions.*;

import com.occasio.backend.enums.EventType;
import com.occasio.backend.enums.Role;
import java.util.Map;
import org.junit.jupiter.api.Test;

public class PaymentWebhookIntegrationTest extends DatabaseSupport {
  @Test
  void rejectsForgedWebhookAndDisabledCheckout() throws Exception {
    var req =
        request(null, "/payments/webhook", Map.of())
            .header("X-Razorpay-Signature", "invalid")
            .header("X-Razorpay-Event-Id", "invalid");
    assertEquals(403, mvc.perform(req).andReturn().getResponse().getStatus());
    var user = actor(Role.PARTICIPANT);
    long id = approved(actor(Role.ORGANIZER), EventType.ENJOY, 1, 100);
    api(user, "/participant/bookings", Map.of("eventId", id, "quantity", 1), 503);
    assertEquals(
        0,
        db.queryForObject(
            "select reserved_count from ticket_categories where event_id=?", Integer.class, id));
  }
}
