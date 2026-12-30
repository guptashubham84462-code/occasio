package com.occasio.backend.repository;

import com.occasio.backend.entity.Notification;
import java.util.List;

public interface NotificationRepository extends LockedRepository<Notification> {
  List<Notification> findAllByUserId(Long userId);

  List<Notification> findAllByUserIdOrderByIdDesc(long user);
}
