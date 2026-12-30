package com.occasio.backend.controller;

import com.occasio.backend.dto.dispute.CreateDisputeRequest;
import com.occasio.backend.dto.dispute.DisputeResponse;
import com.occasio.backend.dto.dispute.ResolveDisputeRequest;
import com.occasio.backend.service.DisputeService;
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
public class DisputeController {
  private final DisputeService service;

  public DisputeController(DisputeService service) {
    this.service = service;
  }

  @GetMapping("/participant/complaints")
  public List<DisputeResponse> mine() {
    return service.list();
  }

  @GetMapping("/admin/complaints")
  public List<DisputeResponse> all() {
    return service.list();
  }

  @PostMapping("/participant/payments/{applicationId}/complaints")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  public void open(@PathVariable long applicationId, @Valid @RequestBody CreateDisputeRequest r) {
    service.open(applicationId, r.text());
  }

  @PostMapping("/admin/complaints/{id}/resolve")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  public void resolve(@PathVariable long id, @Valid @RequestBody ResolveDisputeRequest r) {
    service.resolve(id, r);
  }
}
