package com.occasio.backend.service;

import static org.junit.jupiter.api.Assertions.*;

import com.occasio.backend.dto.dispute.ResolveDisputeRequest;
import com.occasio.backend.entity.PaymentDispute;
import com.occasio.backend.enums.DisputeStatus;
import com.occasio.backend.enums.WorkerPaymentStatus;
import com.occasio.backend.exception.ConflictException;
import com.occasio.backend.repository.PaymentDisputeRepository;
import org.junit.jupiter.api.Test;

public class DisputeServiceTest {
  @Test
  void cannotResolveTwice() {
    var records = org.mockito.Mockito.mock(PaymentDisputeRepository.class);
    var d = new PaymentDispute();
    d.status = DisputeStatus.RESOLVED;
    org.mockito.Mockito.when(records.lock(7)).thenReturn(d);
    var service = new DisputeService(records, null, null, null, null, null, null, null, null, null);
    assertThrows(
        ConflictException.class,
        () -> service.resolve(7, new ResolveDisputeRequest(WorkerPaymentStatus.PAID, "Reviewed")));
  }
}
