package com.occasio.backend.repository;

import com.occasio.backend.exception.ResourceNotFoundException;
import jakarta.persistence.LockModeType;
import java.util.Optional;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.NoRepositoryBean;

@NoRepositoryBean
public interface LockedRepository<T> extends JpaRepository<T, Long> {
  @Lock(LockModeType.PESSIMISTIC_WRITE)
  @Query("select x from #{#entityName} x where id(x) = ?1")
  Optional<T> locked(long id);

  default T require(long id) {
    return findById(id).orElseThrow(ResourceNotFoundException::new);
  }

  default T lock(long id) {
    return locked(id).orElseThrow(ResourceNotFoundException::new);
  }
}
