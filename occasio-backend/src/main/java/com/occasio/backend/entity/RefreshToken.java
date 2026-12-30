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
@Table(name = "refresh_tokens")
public class RefreshToken {
  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  @Column(name = "id")
  public Long id;

  @Column(name = "user_id")
  public Long userId;

  @JdbcTypeCode(SqlTypes.CHAR)
  @Column(name = "token_hash")
  public String tokenHash;

  @JdbcTypeCode(SqlTypes.CHAR)
  @Column(name = "family_id")
  public String familyId;

  @JdbcTypeCode(SqlTypes.TIMESTAMP)
  @Column(name = "expires_at")
  public Instant expiresAt;

  @JdbcTypeCode(SqlTypes.TIMESTAMP)
  @Column(name = "revoked_at")
  public Instant revokedAt;

  @CreationTimestamp
  @JdbcTypeCode(SqlTypes.TIMESTAMP)
  @Column(name = "created_at")
  public Instant createdAt;
}
