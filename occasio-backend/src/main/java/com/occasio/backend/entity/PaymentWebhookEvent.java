package com.occasio.backend.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Entity
@Table(name = "payment_webhook_events")
public class PaymentWebhookEvent {
  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  @Column(name = "id")
  public Long id;

  @Column(name = "provider_event_id")
  public String providerEventId;

  @Column(name = "event_type")
  public String eventType;

  @JdbcTypeCode(SqlTypes.CHAR)
  @Column(name = "payload_sha256")
  public String payloadSha256;

  @Column(name = "processing_status")
  public String processingStatus;

  @CreationTimestamp
  @JdbcTypeCode(SqlTypes.TIMESTAMP)
  @Column(name = "received_at")
  public Instant receivedAt;

  @JdbcTypeCode(SqlTypes.TIMESTAMP)
  @Column(name = "processed_at")
  public Instant processedAt;

  @Column(name = "attempt_count")
  public int attemptCount;

  @Column(name = "last_error_code")
  public String lastErrorCode;
}
