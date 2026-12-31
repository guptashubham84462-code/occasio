package com.occasio.backend.integration;

import static org.junit.jupiter.api.Assertions.*;

import com.occasio.backend.integration.mail.EmailClient;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.actuate.health.HealthContributorRegistry;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.context.ApplicationContext;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT, properties = {
    "spring.datasource.url=${TEST_DB_URL:jdbc:mysql://127.0.0.1:13306/occasio_test}",
    "spring.datasource.username=${TEST_DB_USER:occasio_test}",
    "spring.datasource.password=${TEST_DB_PASSWORD:}",
    "EMAIL_ENABLED=true", "EMAIL_PROVIDER=brevo", "MAIL_FROM=sender@example.org",
    "spring.mail.test-connection=true", "spring.mail.host=127.0.0.1", "spring.mail.port=1",
    "FRONTEND_URL=https://example.org", "CORS_ALLOWED_ORIGINS=https://example.org"
})
@ActiveProfiles("prod")
class ProductionHealthTest {
  @DynamicPropertySource
  static void settings(DynamicPropertyRegistry registry) {
    DatabaseSupport.database(registry);
    String key = UUID.randomUUID().toString();
    registry.add("BREVO_API_KEY", () -> key);
  }

  @Test
  void brevoStartsWithoutSmtpAndKeepsDatabaseHealth(
      @Autowired ApplicationContext context, @Autowired HealthContributorRegistry health,
      @Autowired TestRestTemplate http) {
    context.getBean(EmailClient.class).requireEnabled();
    assertTrue(context.getBeansOfType(JavaMailSender.class).isEmpty());
    assertNull(health.getContributor("mail"));
    assertNotNull(health.getContributor("db"));
    var response = http.getForEntity("/actuator/health", com.fasterxml.jackson.databind.JsonNode.class);
    assertEquals(200, response.getStatusCode().value());
    assertEquals("UP", response.getBody().path("status").asText());
  }
}
