package com.occasio.backend.integration;

import static org.junit.jupiter.api.Assertions.*;

import com.occasio.backend.exception.BusinessException;
import com.occasio.backend.exception.ErrorCode;
import com.occasio.backend.integration.mail.EmailClient;
import com.occasio.backend.util.SecureTokenGenerator;
import jakarta.mail.Session;
import jakarta.mail.internet.InternetAddress;
import jakarta.mail.internet.MimeMessage;
import java.io.BufferedReader;
import java.io.ByteArrayInputStream;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.net.InetAddress;
import java.net.ServerSocket;
import java.nio.charset.StandardCharsets;
import java.util.Properties;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.Test;
import org.springframework.mail.javamail.JavaMailSenderImpl;

class SmtpIntegrationTest {
  private static final String ADDRESS = "recipient@example.invalid";

  // Capture only the test connection on loopback. Never use external credentials or relay mail.
  private static MimeMessage receive(ServerSocket listener, boolean reject) throws Exception {
    try (var socket = listener.accept()) {
      socket.setSoTimeout(5000);
      var in = new BufferedReader(new InputStreamReader(socket.getInputStream(), StandardCharsets.US_ASCII));
      var out = new PrintWriter(socket.getOutputStream(), true, StandardCharsets.US_ASCII);
      out.print("220 localhost SMTP\r\n");
      out.flush();
      String line;
      MimeMessage message = null;
      while ((line = in.readLine()) != null) {
        String response = "250 OK";
        if (line.startsWith("MAIL FROM:")) {
          assertTrue(line.contains("<sender@example.invalid>"));
        } else if (line.startsWith("RCPT TO:")) {
          assertTrue(line.contains("<" + ADDRESS + ">"));
          if (reject) response = "550 5.1.1 Recipient rejected";
        } else if (line.equals("DATA")) {
          out.print("354 Send message\r\n");
          out.flush();
          var content = new StringBuilder();
          while ((line = in.readLine()) != null && !line.equals(".")) {
            content.append(line).append("\r\n");
          }
          message = new MimeMessage(Session.getInstance(new Properties()),
              new ByteArrayInputStream(content.toString().getBytes(StandardCharsets.US_ASCII)));
        } else if (line.equals("QUIT")) {
          response = "221 Closing";
        }
        out.print(response + "\r\n");
        out.flush();
        if ("QUIT".equals(line)) break;
      }
      return message;
    }
  }

  private void exchange(boolean reject) throws Exception {
    try (var executor = Executors.newSingleThreadExecutor();
         var server = new ServerSocket(0, 1, InetAddress.getByName("127.0.0.1"))) {
      server.setSoTimeout(5000);
      var captured = executor.submit(() -> receive(server, reject));
      var transport = new JavaMailSenderImpl();
      transport.setHost("127.0.0.1");
      transport.setPort(server.getLocalPort());
      transport.getJavaMailProperties().setProperty("mail.smtp.timeout", "5000");
      var mail = new EmailClient(transport, true, false, "other@example.invalid",
          "smtp.gmail.com", "sender@example.invalid", "smtp", "");
      String code = SecureTokenGenerator.otp();
      if (reject) {
        var error = assertThrows(BusinessException.class, () -> mail.send(ADDRESS, "Verify", code));
        assertEquals(ErrorCode.EMAIL_DELIVERY_FAILED, error.code);
        assertEquals(503, error.status);
        assertNull(captured.get(6, TimeUnit.SECONDS));
      } else {
        mail.send(ADDRESS, "Verify", code);
        var message = captured.get(6, TimeUnit.SECONDS);
        assertEquals("sender@example.invalid", ((InternetAddress) message.getFrom()[0]).getAddress());
        assertEquals(ADDRESS, message.getAllRecipients()[0].toString());
        assertEquals("Verify", message.getSubject());
        assertTrue(message.getContent().toString().strip().equals(code));
        assertFalse(message.getSubject().contains(code));
      }
    }
  }

  @Test
  void smtpEnvelopeAndMessageUseTheIntendedMailbox() throws Exception {
    exchange(false);
  }

  @Test
  void rejectedRecipientFailsClosed() throws Exception {
    exchange(true);
  }

  @Test
  void disabledOtpDoesNotAttemptDelivery() {
    var mail = new EmailClient(new JavaMailSenderImpl(), false, true,
        "sender@example.invalid", "localhost", "", "smtp", "");
    assertEquals(ErrorCode.EMAIL_DISABLED, assertThrows(BusinessException.class,
        () -> mail.send(ADDRESS, "Verify", SecureTokenGenerator.otp())).code);
  }
}
