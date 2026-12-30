package com.occasio.backend.controller;

import com.occasio.backend.dto.organizer.OrganizerResponse;
import com.occasio.backend.dto.organizer.VerificationDecisionRequest;
import com.occasio.backend.dto.organizer.VerificationRequest;
import com.occasio.backend.dto.organizer.VerificationResponse;
import com.occasio.backend.service.OrganizerService;
import com.occasio.backend.service.OrganizerVerificationService;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class OrganizerVerificationController {
  private final OrganizerService organizers;
  private final OrganizerVerificationService verification;

  public OrganizerVerificationController(
      OrganizerService organizers, OrganizerVerificationService verification) {
    this.organizers = organizers;
    this.verification = verification;
  }

  @GetMapping("/admin/organizers")
  public List<OrganizerResponse> list() {
    return organizers.list();
  }

  @PostMapping("/admin/organizers/{id}/verification")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  public void decide(@PathVariable long id, @Valid @RequestBody VerificationDecisionRequest r) {
    verification.decide(id, r);
  }

  @GetMapping("/admin/organizers/{id}/verification")
  public VerificationResponse view(@PathVariable long id) {
    return verification.view(id);
  }

  @PostMapping("/organizer/verification")
  public VerificationResponse submit(@Valid @RequestBody VerificationRequest r) {
    return verification.submit(r);
  }
}
