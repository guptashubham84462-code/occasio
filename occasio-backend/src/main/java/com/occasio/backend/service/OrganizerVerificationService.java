package com.occasio.backend.service;

import static com.occasio.backend.exception.BusinessException.allow;
import static com.occasio.backend.exception.BusinessException.check;
import static com.occasio.backend.exception.BusinessException.state;

import com.occasio.backend.dto.organizer.VerificationDecisionRequest;
import com.occasio.backend.dto.organizer.VerificationRequest;
import com.occasio.backend.dto.organizer.VerificationResponse;
import com.occasio.backend.entity.VerificationDocument;
import com.occasio.backend.entity.VerificationSubmission;
import com.occasio.backend.enums.NotificationType;
import com.occasio.backend.enums.VerificationStatus;
import com.occasio.backend.exception.ResourceNotFoundException;
import com.occasio.backend.repository.FileMetadataRepository;
import com.occasio.backend.repository.OrganizerProfileRepository;
import com.occasio.backend.repository.VerificationDocumentRepository;
import com.occasio.backend.repository.VerificationSubmissionRepository;
import com.occasio.backend.security.CurrentUserProvider;
import java.time.Instant;
import java.util.Comparator;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class OrganizerVerificationService {
  private final OrganizerProfileRepository profiles;
  private final VerificationSubmissionRepository submissions;
  private final VerificationDocumentRepository docs;
  private final FileMetadataRepository files;
  private final CurrentUserProvider me;
  private final OrganizerService organizers;
  private final AuditLogService audit;
  private final NotificationService notes;

  public OrganizerVerificationService(
      OrganizerProfileRepository profiles,
      VerificationSubmissionRepository submissions,
      VerificationDocumentRepository docs,
      FileMetadataRepository files,
      CurrentUserProvider me,
      OrganizerService organizers,
      AuditLogService audit,
      NotificationService notes) {
    this.profiles = profiles;
    this.submissions = submissions;
    this.docs = docs;
    this.files = files;
    this.me = me;
    this.organizers = organizers;
    this.audit = audit;
    this.notes = notes;
  }

  public void decide(long id, VerificationDecisionRequest r) {
    var p = profiles.lock(id);
    check(r.decision() != VerificationStatus.PENDING, "Invalid decision");
    if (r.decision() == VerificationStatus.REJECTED)
      check(r.note() != null && !r.note().isBlank(), "Explain rejection");
    p.verificationStatus = r.decision();
    p.verificationNote = r.note();
    var v = latest(id);
    state(v.status == VerificationStatus.PENDING, "Already reviewed");
    v.status = r.decision();
    v.note = r.note();
    v.reviewedAt = Instant.now();
    v.reviewedBy = me.id();
    audit.record("organizer", id, v.status.name());
    notes.notify(p.userId, NotificationType.ACCOUNT, "Organizer verification: " + v.status);
  }

  private VerificationSubmission latest(long id) {
    return submissions.findAllByOrganizerId(id).stream()
        .max(Comparator.comparing(v -> v.id))
        .orElseThrow(ResourceNotFoundException::new);
  }

  public VerificationResponse view(long id) {
    var v = latest(id);
    return new VerificationResponse(
        v.id,
        v.status,
        v.note,
        docs.findAllBySubmissionId(v.id).stream().map(d -> d.fileId).toList());
  }

  public VerificationResponse submit(VerificationRequest r) {
    var p = organizers.lock();
    state(p.verificationStatus != VerificationStatus.VERIFIED, "Already verified");
    var v = latest(p.id);
    if (v.status != VerificationStatus.PENDING) {
      v = new VerificationSubmission();
      v.organizerId = p.id;
      submissions.save(v);
    }
    p.verificationStatus = VerificationStatus.PENDING;
    p.verificationNote = null;
    for (long id : r.fileIds()) {
      allow(files.require(id).ownerId == me.id());
      var d = new VerificationDocument();
      d.fileId = id;
      d.submissionId = v.id;
      d.documentType = "PROOF";
      docs.save(d);
    }
    return view(p.id);
  }
}
