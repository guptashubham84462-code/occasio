package com.occasio.backend.integration.mail;

import com.occasio.backend.exception.BusinessException;
import com.occasio.backend.exception.ErrorCode;
import jakarta.mail.internet.AddressException;
import jakarta.mail.internet.InternetAddress;
import java.net.http.HttpClient;
import java.time.Duration;
import java.util.Map;
import org.springframework.http.MediaType;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.web.client.RestClient;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.MailAuthenticationException;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Component;

@Component
public class EmailClient {
  private static final Logger LOG = LoggerFactory.getLogger(EmailClient.class);
  private final JavaMailSender sender;
  private final boolean otpEnabled;
  private final boolean notificationsEnabled;
  private final String from;

  private final RestClient brevo;

  private static RestClient.Builder http() {
    var client = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build();
    var factory = new JdkClientHttpRequestFactory(client);
    factory.setReadTimeout(Duration.ofSeconds(10));
    return RestClient.builder().requestFactory(factory);
  }

  @org.springframework.beans.factory.annotation.Autowired
  public EmailClient(
      @org.springframework.lang.Nullable JavaMailSender sender,
      @Value("${app.email.otp-enabled:${app.email.enabled}}") boolean otpEnabled,
      @Value("${app.email.enabled}") boolean notificationsEnabled,
      @Value("${app.email.from:}") String configuredFrom,
      @Value("${spring.mail.host:}") String host,
      @Value("${spring.mail.username:}") String username,
      @Value("${app.email.provider}") String provider,
      @Value("${app.email.brevo-key:}") String key) {
    this(sender, otpEnabled, notificationsEnabled, configuredFrom, host, username,
        provider, key, http());
  }

  EmailClient(JavaMailSender sender, boolean otpEnabled, boolean notificationsEnabled,
      String configuredFrom, String host, String username, String provider, String key,
      RestClient.Builder builder) {
    boolean api = "brevo".equalsIgnoreCase(provider);
    if (!api && !"smtp".equalsIgnoreCase(provider)) {
      throw new IllegalStateException("EMAIL_PROVIDER must be smtp or brevo");
    }
    if (api && (otpEnabled || notificationsEnabled) && key.isBlank()) {
      throw new IllegalStateException("BREVO_API_KEY is required");
    }
    this.brevo = api ? builder.defaultHeader("api-key", key.strip()).build() : null;
    this.sender = api ? null : java.util.Objects.requireNonNull(sender, "SMTP sender missing");
    this.otpEnabled = otpEnabled;
    this.notificationsEnabled = notificationsEnabled;
    // Personal Gmail authorizes the authenticated mailbox. Avoid an unrelated From header.
    this.from = api ? configuredFrom.strip() : ("smtp.gmail.com".equalsIgnoreCase(host) || configuredFrom.isBlank()
        ? username : configuredFrom).strip();
    if (otpEnabled || notificationsEnabled) {
      try {
        new InternetAddress(from, true).validate();
      } catch (AddressException invalid) {
        throw new IllegalStateException("Configure a valid email sender");
      }
    }
  }

  public void requireEnabled() {
    if (!otpEnabled) {
      throw new BusinessException(503, ErrorCode.EMAIL_DISABLED, "Email verification is disabled");
    }
  }

  public void send(String email, String subject, String body) {
    requireEnabled();
    deliver("OTP", email, subject, body);
  }

  public void notifyUser(String email, String body) {
    if (!notificationsEnabled) {
      throw new BusinessException(503, ErrorCode.EMAIL_DISABLED, "Notifications are disabled");
    }
    deliver("notification", email, "Occasio update", body);
  }

  private void deliver(String kind, String email, String subject, String body) {
    try {
      if (brevo != null) {
        new InternetAddress(email, true).validate();
        var response = brevo.post().uri("https://api.brevo.com/v3/smtp/email")
            .contentType(MediaType.APPLICATION_JSON)
            .body(Map.of("sender", Map.of("name", "Occasio", "email", from),
                "to", java.util.List.of(Map.of("email", email)),
                "subject", subject, "textContent", body))
            .retrieve().toEntity(com.fasterxml.jackson.databind.JsonNode.class);
        var result = response.getBody();
        if (response.getStatusCode().value() != 201 || result == null
            || !result.path("messageId").isTextual() || result.path("messageId").asText().isBlank()) {
          throw new IllegalStateException("Missing Brevo acceptance");
        }
        LOG.info("Brevo accepted Occasio {} submission (HTTP 201)", kind);
        return;
      }
      sender.send(message -> {
        var helper = new MimeMessageHelper(message, "UTF-8");
        helper.setValidateAddresses(true);
        helper.setFrom(from, "Occasio");
        helper.setTo(email);
        helper.setSubject(subject);
        helper.setText(body, false);
      });
      LOG.info("SMTP accepted Occasio {} message", kind);
    } catch (RuntimeException | AddressException failure) {
      // Never log provider bodies, headers, exception messages or mail contents.
      String reason = failure instanceof MailAuthenticationException
          ? "authentication" : failure.getClass().getSimpleName();
      if (failure instanceof org.springframework.web.client.RestClientResponseException response) {
        reason = "HTTP " + response.getStatusCode().value();
      }
      LOG.warn("{} submission failed for {} ({})", brevo == null ? "SMTP" : "Brevo", kind, reason);
      throw new BusinessException(503, ErrorCode.EMAIL_DELIVERY_FAILED, "Email delivery unavailable");
    }
  }
}
