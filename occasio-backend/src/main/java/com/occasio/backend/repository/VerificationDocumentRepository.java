package com.occasio.backend.repository;

import com.occasio.backend.entity.VerificationDocument;
import java.util.List;

public interface VerificationDocumentRepository extends LockedRepository<VerificationDocument> {
  List<VerificationDocument> findAllBySubmissionId(Long submissionId);

  List<VerificationDocument> findAllByFileId(Long fileId);
}
