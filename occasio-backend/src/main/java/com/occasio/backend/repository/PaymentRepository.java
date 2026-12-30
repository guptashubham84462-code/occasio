package com.occasio.backend.repository;

import com.occasio.backend.entity.Payment;
import com.occasio.backend.enums.PaymentStatus;
import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.Lock;

public interface PaymentRepository extends LockedRepository<Payment> {
  List<Payment> findAllByBookingId(Long bookingId);

  List<Payment> findAllByCreditPurchaseId(Long creditPurchaseId);

  @Lock(LockModeType.PESSIMISTIC_WRITE)
  Optional<Payment> findByGatewayOrderId(String gatewayOrderId);

  List<Payment> findAllByStatus(PaymentStatus status);

  List<Payment> findTop50ByStatusOrderByUpdatedAt(PaymentStatus status);
}
