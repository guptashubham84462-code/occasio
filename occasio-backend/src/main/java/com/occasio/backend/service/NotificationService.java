package com.occasio.backend.service;

import com.occasio.backend.dto.notification.NotificationResponse;
import com.occasio.backend.entity.Notification;
import com.occasio.backend.enums.NotificationType;
import com.occasio.backend.repository.NotificationRepository;
import com.occasio.backend.security.CurrentUserProvider;
import java.time.Instant;
import java.util.List;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class NotificationService {
  private final NotificationRepository notes;
  private final CurrentUserProvider me;

  public NotificationService(NotificationRepository notes, CurrentUserProvider me) {
    this.notes = notes;
    this.me = me;
  }

  @Value("${app.email.enabled}")
  boolean email;

  public void notify(long user, NotificationType type, String text) {
    var n = new Notification();
    n.userId = user;
    n.type = type;
    n.text = text;
    if (email) n.deliveryStatus = "PENDING";
    notes.save(n);
  }

  public List<NotificationResponse> list() {
    return notes.findAllByUserIdOrderByIdDesc(me.id()).stream()
        .map(n -> new NotificationResponse(n.id, n.text, n.readAt != null, n.createdAt))
        .toList();
  }

  public void read() {
    for (var n : notes.findAllByUserId(me.id())) if (n.readAt == null) n.readAt = Instant.now();
  }
}
