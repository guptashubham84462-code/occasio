package com.occasio.backend.integration;

import static org.junit.jupiter.api.Assertions.*;

import com.occasio.backend.enums.Role;
import java.util.Map;
import org.junit.jupiter.api.Test;

public class AttendanceIntegrationTest extends DatabaseSupport {
  @Test
  void workToDispute() throws Exception {
    var org = actor(Role.ORGANIZER);
    var user = actor(Role.PARTICIPANT);
    long id = accepted(org, user);
    var pass = api(user, "/participant/attendance", null, 200).get(0);
    var scan = Map.of("code", decodeQr(pass.path("qrImage").asText(), pass.path("code").asText()));
    String paid = "/organizer/payments/" + id + "/mark-paid";
    var reference = Map.of("reference", "external-reference");
    api(org, paid, reference, 409);
    api(org, "/organizer/scan", scan, 409);
    db.update(
        "update work_pay_event_details set check_in_opens_at=utc_timestamp()-interval 1 hour,"
            + " check_out_opens_at=utc_timestamp()-interval 1 minute where event_id=(select"
            + " event_id from work_applications where id=?)",
        id);
    api(org, "/organizer/scan", scan, 200);
    api(org, "/organizer/scan", scan, 200);
    api(org, "/organizer/scan", scan, 409);
    api(org, paid, reference, 204);
    String complaint = "/participant/payments/" + id + "/complaints";
    api(user, complaint, Map.of("text", "Not received"), 204);
    api(user, complaint, Map.of("text", "Repeated"), 409);
    long d = api(user, "/participant/complaints", null, 200).at("/0/id").asLong();
    api(
        actor(Role.ADMIN),
        "/admin/complaints/" + d + "/resolve",
        Map.of("outcome", "PENDING", "note", "Retry"),
        204);
    assertEquals("PENDING", api(user, "/participant/payments", null, 200).at("/0/status").asText());
  }
}
