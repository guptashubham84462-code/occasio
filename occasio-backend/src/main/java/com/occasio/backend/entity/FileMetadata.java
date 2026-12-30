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
@Table(name = "file_metadata")
public class FileMetadata {
  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  @Column(name = "id")
  public Long id;

  @Column(name = "owner_id")
  public Long ownerId;

  @Column(name = "bucket_name")
  public String bucketName;

  @Column(name = "object_key")
  public String objectKey;

  @Column(name = "content_type")
  public String contentType;

  @Column(name = "size_bytes")
  public Long sizeBytes;

  @JdbcTypeCode(SqlTypes.CHAR)
  @Column(name = "sha256")
  public String sha256;

  @Column(name = "is_private")
  public boolean isPrivate = true;

  @CreationTimestamp
  @JdbcTypeCode(SqlTypes.TIMESTAMP)
  @Column(name = "created_at")
  public Instant createdAt;
}
