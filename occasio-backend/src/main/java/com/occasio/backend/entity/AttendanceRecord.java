package com.occasio.backend.entity;

import com.occasio.backend.enums.AttendanceStatus;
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
@Table(name = "attendance_records")
public class AttendanceRecord extends BaseEntity {
  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  @Column(name = "id")
  public Long id;

  @Column(name = "application_id")
  public Long applicationId;

  @Enumerated(EnumType.STRING)
  @JdbcTypeCode(SqlTypes.VARCHAR)
  @Column(name = "status")
  public AttendanceStatus status = AttendanceStatus.NOT_CHECKED_IN;

  @JdbcTypeCode(SqlTypes.TIMESTAMP)
  @Column(name = "check_in_at")
  public Instant checkInAt;

  @JdbcTypeCode(SqlTypes.TIMESTAMP)
  @Column(name = "check_out_at")
  public Instant checkOutAt;

  @Version
  @Column(name = "version")
  public Long version;
}
