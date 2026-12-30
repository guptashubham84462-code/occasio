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
@Table(name = "manual_attendance_actions")
public class ManualAttendanceAction {
  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  @Column(name = "id")
  public Long id;

  @Column(name = "attendance_id")
  public Long attendanceId;

  @Column(name = "actor_id")
  public Long actorId;

  @Column(name = "prior_status")
  public String priorStatus;

  @Column(name = "new_status")
  public String newStatus;

  @Column(name = "reason")
  public String reason;

  @CreationTimestamp
  @JdbcTypeCode(SqlTypes.TIMESTAMP)
  @Column(name = "created_at")
  public Instant createdAt;
}
