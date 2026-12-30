package com.occasio.backend.repository;

import com.occasio.backend.entity.Refund;
import com.occasio.backend.enums.RefundStatus;
import java.util.List;

public interface RefundRepository extends LockedRepository<Refund> {
  List<Refund> findAllByStatus(RefundStatus status);
}
