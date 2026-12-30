package com.occasio.backend.controller;

import com.occasio.backend.dto.notification.NotificationResponse;
import com.occasio.backend.service.NotificationService;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class NotificationController {
  private final NotificationService notes;

  public NotificationController(NotificationService notes) {
    this.notes = notes;
  }

  @GetMapping("/notifications")
  public List<NotificationResponse> list() {
    return notes.list();
  }

  @PostMapping("/notifications/read")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  public void read() {
    notes.read();
  }
}
