package com.occasio.backend.entity;

import com.occasio.backend.enums.NotificationType;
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
@Table(name = "notifications")
public class Notification {
  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  @Column(name = "id")
  public Long id;

  @Column(name = "user_id")
  public Long userId;

  @Enumerated(EnumType.STRING)
  @JdbcTypeCode(SqlTypes.VARCHAR)
  @Column(name = "type")
  public NotificationType type;

  @Column(name = "text")
  public String text;

  @JdbcTypeCode(SqlTypes.TIMESTAMP)
  @Column(name = "read_at")
  public Instant readAt;

  @Column(name = "delivery_status")
  public String deliveryStatus = "IN_APP";

  @Column(name = "attempt_count")
  public int attemptCount;

  @JdbcTypeCode(SqlTypes.TIMESTAMP)
  @Column(name = "next_attempt_at")
  public Instant nextAttemptAt;

  @CreationTimestamp
  @JdbcTypeCode(SqlTypes.TIMESTAMP)
  @Column(name = "created_at")
  public Instant createdAt;
}
