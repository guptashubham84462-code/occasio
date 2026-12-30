package com.occasio.backend.repository;

import com.occasio.backend.entity.RefreshToken;
import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.Lock;

public interface RefreshTokenRepository extends LockedRepository<RefreshToken> {
  List<RefreshToken> findAllByUserId(Long userId);

  @Lock(LockModeType.PESSIMISTIC_WRITE)
  Optional<RefreshToken> findByTokenHash(String tokenHash);

  List<RefreshToken> findAllByFamilyId(String familyId);
}
