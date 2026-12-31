package com.occasio.backend.integration.mail;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.*;
import static org.springframework.test.web.client.response.MockRestResponseCreators.*;

import com.occasio.backend.exception.BusinessException;
import com.occasio.backend.exception.ErrorCode;
import java.net.http.HttpTimeoutException;
import org.junit.jupiter.api.Test;
import org.springframework.http.*;
import org.springframework.mail.javamail.JavaMailSenderImpl;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

class BrevoIntegrationTest {
  private final RestClient.Builder builder = RestClient.builder();
  private final MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
  private final String token = java.util.UUID.randomUUID().toString();

  private EmailClient client(boolean enabled, String key) {
    return new EmailClient(new JavaMailSenderImpl(), enabled, enabled, "from@example.org",
        "smtp.gmail.com", "", "brevo", key, builder);
  }

  @Test
  void acceptsConfirmedSubmission() {
    server.expect(requestTo("https://api.brevo.com/v3/smtp/email"))
        .andExpect(method(HttpMethod.POST))
        .andExpect(header("api-key", token))
        .andExpect(jsonPath("$.sender.email").value("from@example.org"))
        .andExpect(jsonPath("$.to[0].email").value("user@example.org"))
        .andExpect(jsonPath("$.subject").value("Occasio update"))
        .andExpect(jsonPath("$.textContent").value("Booking confirmed"))
        .andRespond(withStatus(HttpStatus.CREATED).contentType(MediaType.APPLICATION_JSON)
            .body("{\"messageId\":\"accepted\"}"));
    client(true, token).notifyUser("user@example.org", "Booking confirmed");
    server.verify();
  }

  @Test
  void rejectsUnconfirmedSubmissions() {
    var mail = client(true, token);
    for (var response : java.util.List.of(withUnauthorizedRequest(), withServerError(),
        withStatus(HttpStatus.TOO_MANY_REQUESTS), withStatus(HttpStatus.CREATED),
        withStatus(HttpStatus.CREATED).contentType(MediaType.APPLICATION_JSON).body("{}"),
        withStatus(HttpStatus.CREATED).contentType(MediaType.APPLICATION_JSON)
            .body("{\"messageId\":\" \"}"),
        withException(new HttpTimeoutException("timeout")))) {
      server.reset();
      server.expect(anything()).andRespond(response);
      var error = assertThrows(BusinessException.class,
          () -> mail.send("user@example.org", "Verification", "Transport test"));
      assertEquals(ErrorCode.EMAIL_DELIVERY_FAILED, error.code);
      assertEquals(503, error.status);
      server.verify();
    }
  }

  @Test
  void disabledNeedsNoKey() {
    assertThrows(IllegalStateException.class, () -> client(true, ""));
    var mail = client(false, "");
    assertThrows(BusinessException.class, mail::requireEnabled);
    assertThrows(BusinessException.class, () -> mail.notifyUser("user@example.org", "Update"));
    server.verify();
  }
}
