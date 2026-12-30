package com.occasio.backend.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.presigner.S3Presigner;

@Configuration
@ConditionalOnProperty(name = "app.storage.enabled", havingValue = "true")
public class S3Config {
  @Bean
  S3Client storage(
      @Value("${app.storage.region}") String region,
      @Value("${app.storage.bucket}") String bucket) {
    if (bucket.isBlank()) throw new IllegalStateException("Missing private bucket");
    return S3Client.builder().region(Region.of(region)).build();
  }

  @Bean
  S3Presigner presigner(@Value("${app.storage.region}") String region) {
    return S3Presigner.builder().region(Region.of(region)).build();
  }
}
