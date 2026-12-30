package com.occasio.backend.entity;

import com.occasio.backend.enums.VerificationStatus;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Entity
@Table(name = "organizer_profiles")
public class OrganizerProfile extends BaseEntity {
  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  @Column(name = "id")
  public Long id;

  @Column(name = "user_id")
  public Long userId;

  @Column(name = "organizer_name")
  public String organizerName;

  @Enumerated(EnumType.STRING)
  @JdbcTypeCode(SqlTypes.VARCHAR)
  @Column(name = "verification_status")
  public VerificationStatus verificationStatus = VerificationStatus.PENDING;

  @Column(name = "verification_note")
  public String verificationNote;

  @Column(name = "credit_balance")
  public int creditBalance;

  @Version
  @Column(name = "version")
  public Long version;
}
