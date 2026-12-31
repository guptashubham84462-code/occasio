package com.occasio.backend.config;

import org.springframework.boot.actuate.autoconfigure.mail.MailHealthContributorAutoConfiguration;
import org.springframework.boot.autoconfigure.AutoConfigurationImportFilter;
import org.springframework.boot.autoconfigure.AutoConfigurationMetadata;
import org.springframework.boot.autoconfigure.mail.MailSenderAutoConfiguration;
import org.springframework.boot.autoconfigure.mail.MailSenderValidatorAutoConfiguration;
import org.springframework.context.EnvironmentAware;
import org.springframework.core.env.Environment;

// SMTP host defaults are present in every profile. Only SMTP may install Boot's mail stack.
public final class MailProviderFilter implements AutoConfigurationImportFilter, EnvironmentAware {
  private boolean smtp;

  @Override
  public void setEnvironment(Environment environment) {
    smtp = "smtp".equalsIgnoreCase(environment.getProperty("app.email.provider", "smtp"));
  }

  @Override
  public boolean[] match(String[] candidates, AutoConfigurationMetadata metadata) {
    boolean[] matches = new boolean[candidates.length];
    for (int i = 0; i < candidates.length; i++) {
      String name = candidates[i];
      matches[i] = smtp || !(MailSenderAutoConfiguration.class.getName().equals(name)
          || MailSenderValidatorAutoConfiguration.class.getName().equals(name)
          || MailHealthContributorAutoConfiguration.class.getName().equals(name));
    }
    return matches;
  }
}
