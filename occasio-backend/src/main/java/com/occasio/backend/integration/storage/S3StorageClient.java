package com.occasio.backend.integration.storage;

import com.occasio.backend.entity.FileMetadata;
import com.occasio.backend.exception.StorageException;
import java.time.Duration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;
import software.amazon.awssdk.services.s3.model.ServerSideEncryption;
import software.amazon.awssdk.services.s3.presigner.S3Presigner;

@Component
@ConditionalOnProperty(name = "app.storage.enabled", havingValue = "true")
public class S3StorageClient {
  private final S3Client client;
  private final S3Presigner signer;

  public S3StorageClient(S3Client client, S3Presigner signer) {
    this.client = client;
    this.signer = signer;
  }

  public void store(FileMetadata file, byte[] bytes) {
    try {
      client.putObject(
          PutObjectRequest.builder()
              .bucket(file.bucketName)
              .key(file.objectKey)
              .contentType(file.contentType)
              .contentDisposition("attachment")
              .serverSideEncryption(ServerSideEncryption.AES256)
              .build(),
          software.amazon.awssdk.core.sync.RequestBody.fromBytes(bytes));
    } catch (software.amazon.awssdk.core.exception.SdkException e) {
      throw new StorageException();
    }
  }

  public String link(FileMetadata file) {
    return signer
        .presignGetObject(
            b ->
                b.signatureDuration(Duration.ofMinutes(3))
                    .getObjectRequest(g -> g.bucket(file.bucketName).key(file.objectKey)))
        .url()
        .toString();
  }
}
