package com.occasio.backend.entity;

import com.occasio.backend.enums.PaymentStatus;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Entity
@Table(name = "credit_purchases")
public class CreditPurchase extends BaseEntity {
  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  @Column(name = "id")
  public Long id;

  @Column(name = "organizer_id")
  public Long organizerId;

  @Column(name = "pack_code")
  public String packCode;

  @Column(name = "credits")
  public int credits;

  @Column(name = "amount_paise")
  public Long amountPaise;

  @JdbcTypeCode(SqlTypes.CHAR)
  @Column(name = "currency")
  public String currency = "INR";

  @Enumerated(EnumType.STRING)
  @JdbcTypeCode(SqlTypes.VARCHAR)
  @Column(name = "status")
  public PaymentStatus status = PaymentStatus.PENDING;

  @Column(name = "idempotency_key")
  public String idempotencyKey;
}
