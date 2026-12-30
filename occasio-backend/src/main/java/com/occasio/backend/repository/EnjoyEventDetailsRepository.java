package com.occasio.backend.repository;

import com.occasio.backend.entity.EnjoyEventDetails;
import java.util.List;

public interface EnjoyEventDetailsRepository extends LockedRepository<EnjoyEventDetails> {
  List<EnjoyEventDetails> findAllByEventId(Long eventId);
}
