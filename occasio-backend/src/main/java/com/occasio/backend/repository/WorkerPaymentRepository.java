package com.occasio.backend.repository;

import com.occasio.backend.entity.WorkerPaymentRecord;
import com.occasio.backend.enums.WorkerPaymentStatus;
import java.util.List;

public interface WorkerPaymentRepository extends LockedRepository<WorkerPaymentRecord> {
  List<WorkerPaymentRecord> findAllByApplicationId(Long applicationId);

  List<WorkerPaymentRecord> findAllByStatus(WorkerPaymentStatus status);
}
