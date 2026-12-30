package com.occasio.backend.repository;

import com.occasio.backend.entity.CreditPurchase;
import com.occasio.backend.enums.PaymentStatus;
import java.util.List;
import java.util.Optional;

public interface CreditPurchaseRepository extends LockedRepository<CreditPurchase> {
  List<CreditPurchase> findAllByOrganizerId(Long organizerId);

  List<CreditPurchase> findAllByStatus(PaymentStatus status);

  Optional<CreditPurchase> findByOrganizerIdAndIdempotencyKey(long owner, String key);
}
