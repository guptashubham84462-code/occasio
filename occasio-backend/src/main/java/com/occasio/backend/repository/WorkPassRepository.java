package com.occasio.backend.repository;

import com.occasio.backend.entity.WorkPass;
import com.occasio.backend.enums.WorkPassStatus;
import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.Lock;

public interface WorkPassRepository extends LockedRepository<WorkPass> {
  List<WorkPass> findAllByApplicationId(Long applicationId);

  @Lock(LockModeType.PESSIMISTIC_WRITE)
  Optional<WorkPass> findByCredentialHash(String credentialHash);

  List<WorkPass> findAllByStatus(WorkPassStatus status);
}
