package com.occasio.backend.scheduler;

import com.occasio.backend.exception.BusinessException;
import com.occasio.backend.integration.mail.EmailClient;
import com.occasio.backend.repository.NotificationRepository;
import com.occasio.backend.repository.UserRepository;
import java.time.Instant;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@org.springframework.boot.autoconfigure.condition.ConditionalOnProperty(
    name = "app.email.enabled",
    havingValue = "true")
@org.springframework.context.annotation.Profile("!test")
public class NotificationRetryScheduler {
  private final JdbcTemplate db;
  private final NotificationRepository notes;
  private final UserRepository users;
  private final EmailClient email;

  public NotificationRetryScheduler(
      JdbcTemplate db, NotificationRepository notes, UserRepository users, EmailClient email) {
    this.db = db;
    this.notes = notes;
    this.users = users;
    this.email = email;
  }

  @Scheduled(fixedDelay = 60000, initialDelay = 30000)
  @Transactional
  public void run() {
    for (long id :
        db.queryForList(
            "select id from notifications where delivery_status='PENDING' and (next_attempt_at is"
                + " null or next_attempt_at<=utc_timestamp()) order by id limit 10 for update skip"
                + " locked",
            Long.class)) {
      var n = notes.require(id);
      var u = users.require(n.userId);
      if (!u.emailVerified) {
        n.deliveryStatus = "IN_APP";
        continue;
      }
      n.attemptCount++;
      try {
        email.notifyUser(u.email, n.text);
        n.deliveryStatus = "SENT";
      } catch (BusinessException unavailable) {
        n.nextAttemptAt = Instant.now().plusSeconds(60L << n.attemptCount);
        if (n.attemptCount >= 5) n.deliveryStatus = "FAILED";
      }
    }
  }
}
