package com.occasio.backend.repository;

import com.occasio.backend.entity.PaymentDispute;
import com.occasio.backend.enums.DisputeStatus;
import java.util.List;

public interface PaymentDisputeRepository extends LockedRepository<PaymentDispute> {
  long countByStatus(com.occasio.backend.enums.DisputeStatus status);

  List<PaymentDispute> findAllByRaisedBy(Long raisedBy);

  List<PaymentDispute> findAllByStatus(DisputeStatus status);
}
