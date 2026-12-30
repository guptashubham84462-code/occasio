package com.occasio.backend.repository;

import com.occasio.backend.entity.OtpVerification;
import com.occasio.backend.enums.OtpPurpose;
import java.util.List;
import java.util.Optional;

public interface OtpVerificationRepository extends LockedRepository<OtpVerification> {
  List<OtpVerification> findAllByUserId(Long userId);

  Optional<OtpVerification> findFirstByUserIdAndPurposeOrderByIdDesc(long user, OtpPurpose purpose);
}
