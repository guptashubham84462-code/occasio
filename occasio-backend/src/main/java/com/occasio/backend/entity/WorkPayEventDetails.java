package com.occasio.backend.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import java.math.BigDecimal;
import java.time.Instant;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Entity
@Table(name = "work_pay_event_details")
public class WorkPayEventDetails {
  @Id
  @Column(name = "event_id")
  public Long eventId;

  @Column(name = "positions")
  public int positions;

  @Column(name = "accepted_count")
  public int acceptedCount;

  @Column(name = "pay_paise")
  public Long payPaise;

  @Column(name = "hours")
  public BigDecimal hours;

  @Column(name = "skills_required")
  public String skillsRequired;

  @JdbcTypeCode(SqlTypes.TIMESTAMP)
  @Column(name = "check_in_opens_at")
  public Instant checkInOpensAt;

  @JdbcTypeCode(SqlTypes.TIMESTAMP)
  @Column(name = "check_in_closes_at")
  public Instant checkInClosesAt;

  @JdbcTypeCode(SqlTypes.TIMESTAMP)
  @Column(name = "check_out_opens_at")
  public Instant checkOutOpensAt;

  @JdbcTypeCode(SqlTypes.TIMESTAMP)
  @Column(name = "check_out_closes_at")
  public Instant checkOutClosesAt;

  @Version
  @Column(name = "version")
  public Long version;
}
