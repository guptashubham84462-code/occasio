package com.occasio.backend.integration.mail;

import com.occasio.backend.exception.BusinessException;
import com.occasio.backend.exception.ErrorCode;
import jakarta.mail.internet.AddressException;
import jakarta.mail.internet.InternetAddress;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.MailAuthenticationException;
import org.springframework.mail.MailException;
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

  public EmailClient(
      JavaMailSender sender,
      @Value("${app.email.otp-enabled:${app.email.enabled}}") boolean otpEnabled,
      @Value("${app.email.enabled}") boolean notificationsEnabled,
      @Value("${app.email.from:}") String configuredFrom,
      @Value("${spring.mail.host:}") String host,
      @Value("${spring.mail.username:}") String username) {
    this.sender = sender;
    this.otpEnabled = otpEnabled;
    this.notificationsEnabled = notificationsEnabled;
    // Personal Gmail authorizes the authenticated mailbox. Avoid an unrelated From header.
    this.from = ("smtp.gmail.com".equalsIgnoreCase(host) || configuredFrom.isBlank()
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
      sender.send(message -> {
        var helper = new MimeMessageHelper(message, "UTF-8");
        helper.setValidateAddresses(true);
        helper.setFrom(from, "Occasio");
        helper.setTo(email);
        helper.setSubject(subject);
        helper.setText(body, false);
      });
      LOG.info("SMTP accepted Occasio {} message", kind);
    } catch (MailException failure) {
      // SMTP exception text may include recipient addresses, headers or message content.
      String reason = failure instanceof MailAuthenticationException
          ? "authentication" : failure.getClass().getSimpleName();
      LOG.warn("SMTP submission failed for {} ({})", kind, reason);
      throw new BusinessException(503, ErrorCode.EMAIL_DELIVERY_FAILED, "Email delivery unavailable");
    }
  }
}
