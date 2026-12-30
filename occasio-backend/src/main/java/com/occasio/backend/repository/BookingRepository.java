package com.occasio.backend.repository;

import com.occasio.backend.entity.Booking;
import com.occasio.backend.enums.BookingStatus;
import java.time.Instant;
import java.util.List;
import java.util.Optional;

public interface BookingRepository extends LockedRepository<Booking> {
  List<Booking> findAllByParticipantId(Long participantId);

  List<Booking> findAllByEventId(Long eventId);

  List<Booking> findAllByStatus(BookingStatus status);

  Optional<Booking> findByParticipantIdAndIdempotencyKey(long user, String key);

  List<Booking> findTop100ByStatusAndReservationExpiresAtBefore(BookingStatus status, Instant now);
}
