package com.occasio.backend.repository;

import com.occasio.backend.entity.VerificationSubmission;
import com.occasio.backend.enums.VerificationStatus;
import java.util.List;

public interface VerificationSubmissionRepository extends LockedRepository<VerificationSubmission> {
  List<VerificationSubmission> findAllByOrganizerId(Long organizerId);

  List<VerificationSubmission> findAllByStatus(VerificationStatus status);
}
