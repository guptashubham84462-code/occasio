package com.occasio.backend.repository;

import com.occasio.backend.entity.CreditLedger;
import java.util.List;

public interface CreditLedgerRepository extends LockedRepository<CreditLedger> {
  List<CreditLedger> findAllByOrganizerId(Long organizerId);

  List<CreditLedger> findAllByEventId(Long eventId);
}
