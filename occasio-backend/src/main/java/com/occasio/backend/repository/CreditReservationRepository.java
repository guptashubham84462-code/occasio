package com.occasio.backend.repository;

import com.occasio.backend.entity.CreditReservation;
import com.occasio.backend.enums.CreditReservationStatus;
import java.util.List;

public interface CreditReservationRepository extends LockedRepository<CreditReservation> {
  List<CreditReservation> findAllByOrganizerId(Long organizerId);

  List<CreditReservation> findAllByEventId(Long eventId);

  List<CreditReservation> findAllByStatus(CreditReservationStatus status);

  long countByOrganizerIdAndStatus(long owner, CreditReservationStatus status);
}
