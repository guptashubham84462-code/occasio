package com.occasio.backend.entity;

import com.occasio.backend.enums.ApplicationStatus;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import java.math.BigDecimal;
import java.time.Instant;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Entity
@Table(name = "work_applications")
public class WorkApplication extends BaseEntity {
  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  @Column(name = "id")
  public Long id;

  @Column(name = "event_id")
  public Long eventId;

  @Column(name = "participant_id")
  public Long participantId;

  @Column(name = "skills")
  public String skills;

  @Column(name = "agreed_pay_paise")
  public Long agreedPayPaise;

  @Column(name = "agreed_hours")
  public BigDecimal agreedHours;

  @Enumerated(EnumType.STRING)
  @JdbcTypeCode(SqlTypes.VARCHAR)
  @Column(name = "status")
  public ApplicationStatus status = ApplicationStatus.PENDING;

  @Column(name = "decided_by")
  public Long decidedBy;

  @JdbcTypeCode(SqlTypes.TIMESTAMP)
  @Column(name = "decided_at")
  public Instant decidedAt;

  @Version
  @Column(name = "version")
  public Long version;
}
