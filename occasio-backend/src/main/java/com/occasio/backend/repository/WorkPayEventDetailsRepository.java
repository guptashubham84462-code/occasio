package com.occasio.backend.repository;

import com.occasio.backend.entity.WorkPayEventDetails;
import java.util.List;

public interface WorkPayEventDetailsRepository extends LockedRepository<WorkPayEventDetails> {
  List<WorkPayEventDetails> findAllByEventId(Long eventId);
}
