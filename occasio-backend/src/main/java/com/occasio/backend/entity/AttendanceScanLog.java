package com.occasio.backend.entity;

import com.occasio.backend.enums.ScanResult;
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
@Table(name = "attendance_scan_logs")
public class AttendanceScanLog {
  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  @Column(name = "id")
  public Long id;

  @Column(name = "organizer_id")
  public Long organizerId;

  @Column(name = "actor_id")
  public Long actorId;

  @Column(name = "event_id")
  public Long eventId;

  @Column(name = "ticket_id")
  public Long ticketId;

  @Column(name = "work_pass_id")
  public Long workPassId;

  @Enumerated(EnumType.STRING)
  @JdbcTypeCode(SqlTypes.VARCHAR)
  @Column(name = "result")
  public ScanResult result;

  @Column(name = "reason_code")
  public String reasonCode;

  @Column(name = "manual_reason")
  public String manualReason;

  @CreationTimestamp
  @JdbcTypeCode(SqlTypes.TIMESTAMP)
  @Column(name = "created_at")
  public Instant createdAt;
}
