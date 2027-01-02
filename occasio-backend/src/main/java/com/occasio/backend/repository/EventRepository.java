package com.occasio.backend.repository;

import com.occasio.backend.entity.Event;
import com.occasio.backend.enums.EventStatus;
import java.util.List;

public interface EventRepository extends LockedRepository<Event> {
  long countByStatus(com.occasio.backend.enums.EventStatus status);

  List<Event> findAllByOrganizerId(Long organizerId);

  List<Event> findAllByStatus(EventStatus status);
}
