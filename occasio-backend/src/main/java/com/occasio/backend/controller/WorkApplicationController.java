package com.occasio.backend.controller;

import com.occasio.backend.dto.application.ApplicationDecisionRequest;
import com.occasio.backend.dto.application.WorkApplicationRequest;
import com.occasio.backend.dto.application.WorkApplicationResponse;
import com.occasio.backend.service.WorkApplicationService;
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
public class WorkApplicationController {
  private final WorkApplicationService apps;

  public WorkApplicationController(WorkApplicationService apps) {
    this.apps = apps;
  }

  @GetMapping("/participant/applications")
  public List<WorkApplicationResponse> participant() {
    return apps.list();
  }

  @GetMapping("/organizer/applications")
  public List<WorkApplicationResponse> organizer() {
    return apps.list();
  }

  @GetMapping("/admin/applications")
  public List<WorkApplicationResponse> admin() {
    return apps.list();
  }

  @PostMapping("/participant/applications")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  public void apply(@Valid @RequestBody WorkApplicationRequest r) {
    apps.apply(r);
  }

  @PostMapping("/participant/applications/{id}/withdraw")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  public void withdraw(@PathVariable long id) {
    apps.withdraw(id);
  }

  @PostMapping("/organizer/applications/{id}/decision")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  public void decide(@PathVariable long id, @Valid @RequestBody ApplicationDecisionRequest r) {
    apps.decide(id, r.decision());
  }
}
