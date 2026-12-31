package com.occasio.backend.config;

import org.springframework.beans.factory.config.BeanPostProcessor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.mail.javamail.JavaMailSenderImpl;

@Configuration
@org.springframework.boot.autoconfigure.condition.ConditionalOnProperty(
    name = "app.email.provider", havingValue = "smtp")
public class MailConfig {
  // Gmail displays app passwords in four groups. Leave other SMTP credentials unchanged.
  @Bean
  static BeanPostProcessor gmailAppPassword() {
    return new BeanPostProcessor() {
      @Override
      public Object postProcessBeforeInitialization(Object bean, String name) {
        if (bean instanceof JavaMailSenderImpl mail
            && "smtp.gmail.com".equalsIgnoreCase(mail.getHost())
            && mail.getPassword() != null
            && mail.getPassword().matches("[A-Za-z]{4}( [A-Za-z]{4}){3}")) {
          mail.setPassword(mail.getPassword().replace(" ", ""));
        }
        return bean;
      }
    };
  }
}
