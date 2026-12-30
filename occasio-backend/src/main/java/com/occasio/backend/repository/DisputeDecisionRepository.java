package com.occasio.backend.repository;

import com.occasio.backend.entity.DisputeDecision;
import java.util.List;

public interface DisputeDecisionRepository extends LockedRepository<DisputeDecision> {
  List<DisputeDecision> findAllByDisputeId(Long disputeId);
}
