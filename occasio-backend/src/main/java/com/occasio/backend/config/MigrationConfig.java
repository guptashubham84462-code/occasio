package com.occasio.backend.config;

import java.sql.SQLException;
import org.springframework.boot.autoconfigure.flyway.FlywayMigrationStrategy;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration(proxyBeanMethods = false)
public class MigrationConfig {
  @Bean
  FlywayMigrationStrategy verifyDatabaseBeforeMigration() {
    return flyway -> {
      // TiDB can accept CHECK syntax without creating the constraints.
      try (var connection = flyway.getConfiguration().getDataSource().getConnection();
          var statement = connection.createStatement();
          var version = statement.executeQuery("SELECT VERSION()")) {
        if (version.next() && version.getString(1).contains("TiDB")) {
          try (var query = connection.createStatement();
              var flags = query.executeQuery(
                  "SELECT @@global.tidb_enable_check_constraint,"
                      + " @@global.tidb_enable_foreign_key, @@session.foreign_key_checks")) {
            if (!flags.next() || !flags.getBoolean(1) || !flags.getBoolean(2)
                || !flags.getBoolean(3)) {
              throw new IllegalStateException(
                  "TiDB requires CHECK and foreign key enforcement before Flyway can run.");
            }
          }
        }
      } catch (SQLException ex) {
        throw new IllegalStateException("Could not verify database constraint enforcement", ex);
      }
      flyway.migrate();
    };
  }
}
