package com.occasio.backend.scheduler;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
@org.springframework.context.annotation.Profile("!test")
public class TokenCleanupScheduler {
  private final JdbcTemplate db;

  public TokenCleanupScheduler(JdbcTemplate db) {
    this.db = db;
  }

  @Scheduled(fixedDelay = 3600000, initialDelay = 30000)
  public void run() {
    db.update(
        "delete from otp_verifications where expires_at < utc_timestamp() - interval 1 day limit"
            + " 5000");
    db.update(
        "delete from refresh_tokens where expires_at < utc_timestamp() - interval 7 day limit"
            + " 5000");
  }
}
