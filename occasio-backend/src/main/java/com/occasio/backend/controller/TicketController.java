package com.occasio.backend.controller;

import com.occasio.backend.dto.ticket.TicketResponse;
import com.occasio.backend.service.TicketService;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class TicketController {
  private final TicketService tickets;

  public TicketController(TicketService tickets) {
    this.tickets = tickets;
  }

  @GetMapping("/participant/bookings/{id}/tickets")
  public List<TicketResponse> tickets(@PathVariable long id) {
    return tickets.list(id);
  }
}
