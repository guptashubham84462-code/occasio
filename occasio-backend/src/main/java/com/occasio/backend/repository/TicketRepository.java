package com.occasio.backend.repository;

import com.occasio.backend.entity.Ticket;
import com.occasio.backend.enums.TicketStatus;
import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.Lock;

public interface TicketRepository extends LockedRepository<Ticket> {
  List<Ticket> findAllByBookingItemId(Long bookingItemId);

  @Lock(LockModeType.PESSIMISTIC_WRITE)
  Optional<Ticket> findByCredentialHash(String credentialHash);

  List<Ticket> findAllByStatus(TicketStatus status);
}
