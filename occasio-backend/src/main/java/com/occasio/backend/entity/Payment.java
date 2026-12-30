package com.occasio.backend.entity;

import com.occasio.backend.enums.PaymentPurpose;
import com.occasio.backend.enums.PaymentStatus;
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
@Table(name = "payments")
public class Payment extends BaseEntity {
  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  @Column(name = "id")
  public Long id;

  @Column(name = "booking_id")
  public Long bookingId;

  @Column(name = "credit_purchase_id")
  public Long creditPurchaseId;

  @Enumerated(EnumType.STRING)
  @JdbcTypeCode(SqlTypes.VARCHAR)
  @Column(name = "purpose")
  public PaymentPurpose purpose;

  @Column(name = "gateway_order_id")
  public String gatewayOrderId;

  @Column(name = "gateway_payment_id")
  public String gatewayPaymentId;

  @Column(name = "amount_paise")
  public Long amountPaise;

  @JdbcTypeCode(SqlTypes.CHAR)
  @Column(name = "currency")
  public String currency = "INR";

  @Enumerated(EnumType.STRING)
  @JdbcTypeCode(SqlTypes.VARCHAR)
  @Column(name = "status")
  public PaymentStatus status = PaymentStatus.PENDING;

  @JdbcTypeCode(SqlTypes.TIMESTAMP)
  @Column(name = "verified_at")
  public Instant verifiedAt;

  @Version
  @Column(name = "version")
  public Long version;

  @Column(name = "checkout_url")
  public String checkoutUrl;
}
