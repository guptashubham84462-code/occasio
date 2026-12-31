package com.occasio.backend.integration;

import static org.assertj.core.api.Assertions.assertThat;

import com.occasio.backend.config.MailConfig;
import org.junit.jupiter.api.Test;
import org.springframework.boot.actuate.autoconfigure.mail.MailHealthContributorAutoConfiguration;
import org.springframework.boot.autoconfigure.ImportAutoConfiguration;
import org.springframework.boot.autoconfigure.mail.MailSenderAutoConfiguration;
import org.springframework.boot.autoconfigure.mail.MailSenderValidatorAutoConfiguration;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.mail.javamail.JavaMailSenderImpl;

class MailProviderTest {
  @ImportAutoConfiguration({MailSenderAutoConfiguration.class,
      MailSenderValidatorAutoConfiguration.class, MailHealthContributorAutoConfiguration.class})
  static class MailStack {}

  private final ApplicationContextRunner runner = new ApplicationContextRunner()
      .withUserConfiguration(MailStack.class, MailConfig.class)
      .withPropertyValues("spring.mail.host=smtp.gmail.com", "management.health.mail.enabled=true");

  @Test
  void gmailRetainsSenderAndHealth() {
    runner.withPropertyValues("app.email.provider=smtp").run(context -> {
      assertThat(context).hasSingleBean(JavaMailSenderImpl.class).hasBean("mailHealthContributor");
      assertThat(context.getBean(JavaMailSenderImpl.class).getHost()).isEqualTo("smtp.gmail.com");
    });
  }

  @Test
  void brevoSkipsSmtpEvenWithConnectionTestEnabled() {
    runner.withPropertyValues("app.email.provider=brevo", "spring.mail.test-connection=true",
        "spring.mail.host=127.0.0.1", "spring.mail.port=1").run(context ->
        assertThat(context).hasNotFailed().doesNotHaveBean(JavaMailSenderImpl.class)
            .doesNotHaveBean("mailHealthContributor"));
  }
}
