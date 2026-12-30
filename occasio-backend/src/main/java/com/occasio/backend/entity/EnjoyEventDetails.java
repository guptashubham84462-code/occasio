package com.occasio.backend.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Entity
@Table(name = "enjoy_event_details")
public class EnjoyEventDetails {
  @Id
  @Column(name = "event_id")
  public Long eventId;

  @JdbcTypeCode(SqlTypes.TIMESTAMP)
  @Column(name = "entry_opens_at")
  public Instant entryOpensAt;

  @JdbcTypeCode(SqlTypes.TIMESTAMP)
  @Column(name = "entry_closes_at")
  public Instant entryClosesAt;
}
