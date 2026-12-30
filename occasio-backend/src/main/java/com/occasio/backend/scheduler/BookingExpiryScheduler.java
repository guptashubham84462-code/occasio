package com.occasio.backend.scheduler;

import com.occasio.backend.enums.BookingStatus;
import com.occasio.backend.repository.BookingRepository;
import com.occasio.backend.service.BookingService;
import java.time.Instant;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
@org.springframework.context.annotation.Profile("!test")
public class BookingExpiryScheduler {
  private final BookingRepository bookings;
  private final BookingService service;

  public BookingExpiryScheduler(BookingRepository bookings, BookingService service) {
    this.bookings = bookings;
    this.service = service;
  }

  @Scheduled(fixedDelay = 30000, initialDelay = 30000)
  public void run() {
    for (var b :
        bookings.findTop100ByStatusAndReservationExpiresAtBefore(
            BookingStatus.PENDING_PAYMENT, Instant.now())) service.expire(b.id);
  }
}
