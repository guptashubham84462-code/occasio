package com.occasio.backend.entity;

import com.occasio.backend.enums.EventStatus;
import com.occasio.backend.enums.EventType;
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
import java.time.LocalDate;
import java.time.LocalTime;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Entity
@Table(name = "events")
public class Event extends BaseEntity {
  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  @Column(name = "id")
  public Long id;

  @Column(name = "organizer_id")
  public Long organizerId;

  @Enumerated(EnumType.STRING)
  @JdbcTypeCode(SqlTypes.VARCHAR)
  @Column(name = "type")
  public EventType type;

  @Column(name = "title")
  public String title;

  @Column(name = "description")
  public String description;

  @Column(name = "category")
  public String category;

  @Column(name = "event_date")
  public LocalDate eventDate;

  @Column(name = "event_time")
  public LocalTime eventTime;

  @Column(name = "zone_id")
  public String zoneId = "Asia/Kolkata";

  @Column(name = "venue")
  public String venue;

  @Column(name = "city")
  public String city;

  @Enumerated(EnumType.STRING)
  @JdbcTypeCode(SqlTypes.VARCHAR)
  @Column(name = "status")
  public EventStatus status = EventStatus.DRAFT;

  @Column(name = "note")
  public String note;

  @Column(name = "image_url")
  public String imageUrl;

  @Column(name = "image_file_id")
  public Long imageFileId;

  @Column(name = "reviewed_by")
  public Long reviewedBy;

  @JdbcTypeCode(SqlTypes.TIMESTAMP)
  @Column(name = "reviewed_at")
  public Instant reviewedAt;

  @Version
  @Column(name = "version")
  public Long version;
}
