package com.occasio.backend.controller;

import com.occasio.backend.dto.event.CreateEventRequest;
import com.occasio.backend.dto.event.EventCancellationRequest;
import com.occasio.backend.dto.event.EventResponse;
import com.occasio.backend.dto.event.UpdateEventRequest;
import com.occasio.backend.service.EventApprovalService;
import com.occasio.backend.service.EventService;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class OrganizerEventController {
  private final EventService events;
  private final EventApprovalService approval;

  public OrganizerEventController(EventService events, EventApprovalService approval) {
    this.events = events;
    this.approval = approval;
  }

  @GetMapping("/organizer/events")
  public List<EventResponse> list() {
    return events.own();
  }

  @PostMapping("/organizer/events")
  public EventResponse create(@Valid @RequestBody CreateEventRequest r) {
    return events.save(null, r);
  }

  @PutMapping("/organizer/events/{id}")
  public EventResponse update(@PathVariable long id, @Valid @RequestBody UpdateEventRequest r) {
    return events.save(id, r.create());
  }

  @PostMapping("/organizer/events/{id}/submit")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  public void submit(@PathVariable long id) {
    approval.submit(id);
  }

  @PostMapping("/organizer/events/{id}/cancel")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  public void cancel(@PathVariable long id, @Valid @RequestBody EventCancellationRequest r) {
    approval.cancel(id, r.reason());
  }
}
