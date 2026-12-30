package com.occasio.backend.entity;

import com.occasio.backend.enums.TicketStatus;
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
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Entity
@Table(name = "tickets")
public class Ticket {
  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  @Column(name = "id")
  public Long id;

  @Column(name = "booking_item_id")
  public Long bookingItemId;

  @Column(name = "ticket_number")
  public int ticketNumber;

  @JdbcTypeCode(SqlTypes.CHAR)
  @Column(name = "credential_hash")
  public String credentialHash;

  @Column(name = "credential_ciphertext")
  public byte[] credentialCiphertext;

  @Enumerated(EnumType.STRING)
  @JdbcTypeCode(SqlTypes.VARCHAR)
  @Column(name = "status")
  public TicketStatus status = TicketStatus.ISSUED;

  @JdbcTypeCode(SqlTypes.TIMESTAMP)
  @Column(name = "used_at")
  public Instant usedAt;

  @CreationTimestamp
  @JdbcTypeCode(SqlTypes.TIMESTAMP)
  @Column(name = "created_at")
  public Instant createdAt;

  @Version
  @Column(name = "version")
  public Long version;
}
