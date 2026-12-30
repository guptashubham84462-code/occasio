package com.occasio.backend.service;

import com.occasio.backend.dto.attendance.WorkPassResponse;
import com.occasio.backend.entity.WorkPass;
import com.occasio.backend.enums.WorkPassStatus;
import com.occasio.backend.repository.WorkPassRepository;
import com.occasio.backend.util.QrCodeGenerator;
import com.occasio.backend.util.SecureTokenGenerator;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class WorkPassService {
  private final WorkPassRepository passes;
  private final QrCodeGenerator qr;

  public WorkPassService(WorkPassRepository passes, QrCodeGenerator qr) {
    this.passes = passes;
    this.qr = qr;
  }

  public void issue(long application) {
    String token = SecureTokenGenerator.token();
    var p = new WorkPass();
    p.applicationId = application;
    p.credentialHash = SecureTokenGenerator.hash(token);
    p.credentialCiphertext = qr.encrypt(token);
    passes.save(p);
  }

  public WorkPassResponse show(long id) {
    var p = passes.findAllByApplicationId(id).getFirst();
    if (p.status != WorkPassStatus.ACTIVE) return new WorkPassResponse(null, null);
    String code = qr.decrypt(p.credentialCiphertext);
    return new WorkPassResponse(code, qr.image(code));
  }

  public void close(long id, WorkPassStatus status) {
    var p = passes.findAllByApplicationId(id).getFirst();
    p.status = status;
    p.credentialCiphertext = null;
  }
}
