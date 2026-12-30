package com.occasio.backend.service;

import static org.junit.jupiter.api.Assertions.*;

import com.occasio.backend.entity.OrganizerProfile;
import com.occasio.backend.enums.CreditReservationStatus;
import com.occasio.backend.repository.CreditReservationRepository;
import org.junit.jupiter.api.Test;

public class CreditServiceTest {
  @Test
  void subtractsOnlyHeldCredits() {
    var holds = org.mockito.Mockito.mock(CreditReservationRepository.class);
    var p = new OrganizerProfile();
    p.id = 1L;
    p.creditBalance = 3;
    org.mockito.Mockito.when(
            holds.countByOrganizerIdAndStatus(1L, CreditReservationStatus.RESERVED))
        .thenReturn(2L);
    assertEquals(1, new CreditService(null, holds, null, null, null, null).available(p));
    assertEquals(3, p.creditBalance);
  }
}
