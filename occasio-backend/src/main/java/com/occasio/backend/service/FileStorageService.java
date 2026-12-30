package com.occasio.backend.service;

import static com.occasio.backend.exception.BusinessException.allow;
import static com.occasio.backend.exception.BusinessException.check;

import com.occasio.backend.dto.file.FileUploadResponse;
import com.occasio.backend.entity.FileMetadata;
import com.occasio.backend.enums.Role;
import com.occasio.backend.exception.StorageException;
import com.occasio.backend.integration.storage.S3StorageClient;
import com.occasio.backend.repository.FileMetadataRepository;
import com.occasio.backend.repository.VerificationDocumentRepository;
import com.occasio.backend.security.CurrentUserProvider;
import com.occasio.backend.util.SecureTokenGenerator;
import java.util.HexFormat;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

@Service
@Transactional
public class FileStorageService {
  private final Optional<S3StorageClient> storage;
  private final FileMetadataRepository files;
  private final VerificationDocumentRepository documents;
  private final CurrentUserProvider me;

  public FileStorageService(
      Optional<S3StorageClient> storage,
      FileMetadataRepository files,
      VerificationDocumentRepository documents,
      CurrentUserProvider me) {
    this.storage = storage;
    this.files = files;
    this.documents = documents;
    this.me = me;
  }

  @Value("${app.storage.bucket}")
  String bucket;

  public FileUploadResponse upload(MultipartFile file) {
    var client = storage.orElseThrow(StorageException::new);
    check(!file.isEmpty() && file.getSize() <= 5242880, "Invalid size");
    byte[] bytes;
    try {
      bytes = file.getBytes();
    } catch (java.io.IOException e) {
      throw new StorageException();
    }
    String header = HexFormat.of().formatHex(bytes, 0, Math.min(8, bytes.length));
    String type =
        header.startsWith("255044462d")
            ? "application/pdf"
            : header.startsWith("ffd8ff")
                ? "image/jpeg"
                : header.equals("89504e470d0a1a0a") ? "image/png" : null;
    check(type != null && type.equals(file.getContentType()), "Upload PDF, JPEG or PNG");
    var f = new FileMetadata();
    f.ownerId = me.id();
    f.contentType = type;
    f.sizeBytes = file.getSize();
    f.objectKey = "verification/" + UUID.randomUUID();
    f.bucketName = bucket;
    f.sha256 = SecureTokenGenerator.hash(bytes);
    files.save(f);
    client.store(f, bytes);
    return new FileUploadResponse(f.id, type, f.sizeBytes);
  }

  public Map<String, String> download(long id) {
    var f = files.require(id);
    allow(f.ownerId == me.id() || me.is(Role.ADMIN) && !documents.findAllByFileId(id).isEmpty());
    return Map.of("url", storage.orElseThrow(StorageException::new).link(f));
  }
}
