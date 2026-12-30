package com.occasio.backend.service;

import static org.junit.jupiter.api.Assertions.*;

import com.occasio.backend.entity.WorkApplication;
import com.occasio.backend.enums.ApplicationStatus;
import com.occasio.backend.exception.ConflictException;
import com.occasio.backend.repository.WorkApplicationRepository;
import com.occasio.backend.security.ResourceAuthorizationService;
import org.junit.jupiter.api.Test;

public class WorkApplicationServiceTest {
  @Test
  void withdrawalOnlyWhilePending() {
    var apps = org.mockito.Mockito.mock(WorkApplicationRepository.class);
    var access = org.mockito.Mockito.mock(ResourceAuthorizationService.class);
    var a = new WorkApplication();
    a.participantId = 5L;
    a.status = ApplicationStatus.ACCEPTED;
    org.mockito.Mockito.when(apps.lock(3)).thenReturn(a);
    var service =
        new WorkApplicationService(apps, null, access, null, null, null, null, null, null, null);
    assertThrows(ConflictException.class, () -> service.withdraw(3));
    org.mockito.Mockito.verify(access).participant(5);
    assertEquals(ApplicationStatus.ACCEPTED, a.status);
  }
}
