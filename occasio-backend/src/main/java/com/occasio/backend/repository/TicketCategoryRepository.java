package com.occasio.backend.repository;

import com.occasio.backend.entity.TicketCategory;
import java.util.List;

public interface TicketCategoryRepository extends LockedRepository<TicketCategory> {
  List<TicketCategory> findAllByEventId(Long eventId);
}
