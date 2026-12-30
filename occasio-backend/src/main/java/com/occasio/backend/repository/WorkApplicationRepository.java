package com.occasio.backend.repository;

import com.occasio.backend.entity.WorkApplication;
import com.occasio.backend.enums.ApplicationStatus;
import java.util.List;

public interface WorkApplicationRepository extends LockedRepository<WorkApplication> {
  List<WorkApplication> findAllByEventId(Long eventId);

  List<WorkApplication> findAllByParticipantId(Long participantId);

  List<WorkApplication> findAllByStatus(ApplicationStatus status);
}
