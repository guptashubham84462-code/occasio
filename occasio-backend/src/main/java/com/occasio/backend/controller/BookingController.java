package com.occasio.backend.controller;

import com.occasio.backend.dto.booking.BookingRequest;
import com.occasio.backend.dto.booking.BookingResponse;
import com.occasio.backend.service.BookingService;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class BookingController {
  private final BookingService service;

  public BookingController(BookingService service) {
    this.service = service;
  }

  @GetMapping("/participant/bookings")
  public List<BookingResponse> mine() {
    return service.list();
  }

  @GetMapping("/admin/bookings")
  public List<BookingResponse> all() {
    return service.list();
  }

  @PostMapping("/participant/bookings")
  public BookingResponse book(
      @Valid @RequestBody BookingRequest r,
      @RequestHeader(value = "Idempotency-Key", required = false) String key) {
    return service.book(r, key);
  }
}
