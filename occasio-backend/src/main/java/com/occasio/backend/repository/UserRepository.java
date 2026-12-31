package com.occasio.backend.repository;

import com.occasio.backend.entity.User;
import com.occasio.backend.enums.UserStatus;
import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.Lock;

public interface UserRepository extends LockedRepository<User> {
  boolean existsByEmailOrPhone(String email, String phone);

  @Lock(LockModeType.PESSIMISTIC_WRITE)
  Optional<User> findByEmail(String email);

  List<User> findAllByStatus(UserStatus status);
}
