package com.occasio.backend.entity;

import com.occasio.backend.enums.WorkerPaymentStatus;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import java.time.Instant;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Entity
@Table(name = "worker_payment_records")
public class WorkerPaymentRecord extends BaseEntity {
  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  @Column(name = "id")
  public Long id;

  @Column(name = "application_id")
  public Long applicationId;

  @Column(name = "amount_paise")
  public Long amountPaise;

  @Enumerated(EnumType.STRING)
  @JdbcTypeCode(SqlTypes.VARCHAR)
  @Column(name = "status")
  public WorkerPaymentStatus status = WorkerPaymentStatus.PENDING;

  @Column(name = "source")
  public String source = "ORGANIZER_REPORTED";

  @Column(name = "reference")
  public String reference;

  @Column(name = "reported_by")
  public Long reportedBy;

  @JdbcTypeCode(SqlTypes.TIMESTAMP)
  @Column(name = "reported_at")
  public Instant reportedAt;

  @Version
  @Column(name = "version")
  public Long version;
}
