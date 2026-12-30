package com.occasio.backend.integration;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

public class DatabaseMigrationTest extends DatabaseSupport {
  @Test
  void schemaIsCurrent() {
    assertEquals(
        12,
        db.queryForObject(
            "select count(*) from flyway_schema_history where success=1 and type='SQL'",
            Integer.class));
    assertEquals(1, db.queryForObject("select 1", Integer.class));
  }
}
