package com.occasio.backend.controller;

import com.occasio.backend.dto.file.FileUploadResponse;
import com.occasio.backend.service.FileStorageService;
import java.util.Map;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class FileController {
  private final FileStorageService files;

  public FileController(FileStorageService files) {
    this.files = files;
  }

  @PostMapping(value = "/organizer/files", consumes = "multipart/form-data")
  public FileUploadResponse upload(
      @RequestPart("file") org.springframework.web.multipart.MultipartFile file) {
    return files.upload(file);
  }

  @GetMapping("/files/{id}")
  public Map<String, String> download(@PathVariable long id) {
    return files.download(id);
  }
}
