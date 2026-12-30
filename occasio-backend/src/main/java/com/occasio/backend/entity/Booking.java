package com.occasio.backend.entity;

import com.occasio.backend.enums.BookingStatus;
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
@Table(name = "bookings")
public class Booking extends BaseEntity {
  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  @Column(name = "id")
  public Long id;

  @Column(name = "participant_id")
  public Long participantId;

  @Column(name = "event_id")
  public Long eventId;

  @Column(name = "reference")
  public String reference;

  @Column(name = "quantity")
  public int quantity;

  @Column(name = "total_paise")
  public Long totalPaise;

  @JdbcTypeCode(SqlTypes.CHAR)
  @Column(name = "currency")
  public String currency = "INR";

  @Enumerated(EnumType.STRING)
  @JdbcTypeCode(SqlTypes.VARCHAR)
  @Column(name = "status")
  public BookingStatus status = BookingStatus.PENDING_PAYMENT;

  @JdbcTypeCode(SqlTypes.TIMESTAMP)
  @Column(name = "reservation_expires_at")
  public Instant reservationExpiresAt;

  @Column(name = "idempotency_key")
  public String idempotencyKey;

  @Version
  @Column(name = "version")
  public Long version;
}
