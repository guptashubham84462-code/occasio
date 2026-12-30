package com.occasio.backend.entity;

import com.occasio.backend.enums.CreditTransactionType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Entity
@Table(name = "credit_ledger")
public class CreditLedger {
  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  @Column(name = "id")
  public Long id;

  @Column(name = "organizer_id")
  public Long organizerId;

  @Column(name = "purchase_id")
  public Long purchaseId;

  @Column(name = "event_id")
  public Long eventId;

  @Column(name = "actor_id")
  public Long actorId;

  @Enumerated(EnumType.STRING)
  @JdbcTypeCode(SqlTypes.VARCHAR)
  @Column(name = "transaction_type")
  public CreditTransactionType transactionType;

  @Column(name = "credit_change")
  public int creditChange;

  @Column(name = "description")
  public String description;

  @Column(name = "operation_key")
  public String operationKey;

  @CreationTimestamp
  @JdbcTypeCode(SqlTypes.TIMESTAMP)
  @Column(name = "created_at")
  public Instant createdAt;
}
