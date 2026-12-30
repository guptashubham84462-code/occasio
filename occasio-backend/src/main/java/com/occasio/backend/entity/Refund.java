package com.occasio.backend.entity;

import com.occasio.backend.enums.RefundStatus;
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
@Table(name = "refunds")
public class Refund extends BaseEntity {
  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  @Column(name = "id")
  public Long id;

  @Column(name = "payment_id")
  public Long paymentId;

  @Column(name = "gateway_refund_id")
  public String gatewayRefundId;

  @Column(name = "idempotency_key")
  public String idempotencyKey;

  @Column(name = "amount_paise")
  public Long amountPaise;

  @Enumerated(EnumType.STRING)
  @JdbcTypeCode(SqlTypes.VARCHAR)
  @Column(name = "status")
  public RefundStatus status = RefundStatus.PENDING;

  @Column(name = "reason")
  public String reason;
}
