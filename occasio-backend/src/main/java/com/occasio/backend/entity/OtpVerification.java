package com.occasio.backend.entity;

import com.occasio.backend.enums.OtpPurpose;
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
@Table(name = "otp_verifications")
public class OtpVerification {
  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  @Column(name = "id")
  public Long id;

  @Column(name = "user_id")
  public Long userId;

  @Enumerated(EnumType.STRING)
  @JdbcTypeCode(SqlTypes.VARCHAR)
  @Column(name = "purpose")
  public OtpPurpose purpose;

  @JdbcTypeCode(SqlTypes.CHAR)
  @Column(name = "otp_hash")
  public String otpHash;

  @JdbcTypeCode(SqlTypes.TIMESTAMP)
  @Column(name = "expires_at")
  public Instant expiresAt;

  @Column(name = "attempts")
  public int attempts;

  @JdbcTypeCode(SqlTypes.TIMESTAMP)
  @Column(name = "consumed_at")
  public Instant consumedAt;

  @CreationTimestamp
  @JdbcTypeCode(SqlTypes.TIMESTAMP)
  @Column(name = "created_at")
  public Instant createdAt;
}
