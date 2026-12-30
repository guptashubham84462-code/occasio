package com.occasio.backend.controller;

import com.occasio.backend.dto.event.EventFilterRequest;
import com.occasio.backend.dto.event.EventResponse;
import com.occasio.backend.dto.event.EventReviewRequest;
import com.occasio.backend.service.EventApprovalService;
import com.occasio.backend.service.EventService;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class EventController {
  private final EventService events;
  private final EventApprovalService approval;

  public EventController(EventService events, EventApprovalService approval) {
    this.events = events;
    this.approval = approval;
  }

  @GetMapping("/events")
  public List<EventResponse> upcoming(@ModelAttribute EventFilterRequest filter) {
    return events.upcoming(filter);
  }

  @GetMapping("/admin/events")
  public List<EventResponse> all() {
    return events.all();
  }

  @PostMapping("/admin/events/{id}/review")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  public void review(@PathVariable long id, @Valid @RequestBody EventReviewRequest r) {
    approval.review(id, r);
  }
}
