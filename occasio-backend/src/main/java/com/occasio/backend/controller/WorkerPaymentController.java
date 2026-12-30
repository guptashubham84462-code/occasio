package com.occasio.backend.controller;

import com.occasio.backend.dto.workerpayment.MarkPaymentPaidRequest;
import com.occasio.backend.dto.workerpayment.WorkerPaymentResponse;
import com.occasio.backend.service.WorkerPaymentService;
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
public class WorkerPaymentController {
  private final WorkerPaymentService service;

  public WorkerPaymentController(WorkerPaymentService service) {
    this.service = service;
  }

  @GetMapping("/participant/payments")
  public List<WorkerPaymentResponse> mine() {
    return service.list();
  }

  @GetMapping("/organizer/payments")
  public List<WorkerPaymentResponse> team() {
    return service.list();
  }

  @GetMapping("/admin/payments")
  public List<WorkerPaymentResponse> all() {
    return service.list();
  }

  @PostMapping("/organizer/payments/{applicationId}/mark-paid")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  public void report(
      @PathVariable long applicationId, @Valid @RequestBody MarkPaymentPaidRequest r) {
    service.paid(applicationId, r.reference());
  }
}
