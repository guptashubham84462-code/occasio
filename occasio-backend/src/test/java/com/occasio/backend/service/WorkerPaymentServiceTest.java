package com.occasio.backend.service;

import static org.junit.jupiter.api.Assertions.*;

import com.occasio.backend.dto.event.EventResponse;
import com.occasio.backend.entity.AttendanceRecord;
import com.occasio.backend.entity.User;
import com.occasio.backend.entity.WorkApplication;
import com.occasio.backend.entity.WorkerPaymentRecord;
import com.occasio.backend.enums.ApplicationStatus;
import com.occasio.backend.enums.Role;
import com.occasio.backend.mapper.EventMapper;
import com.occasio.backend.mapper.WorkerPaymentMapper;
import com.occasio.backend.repository.AttendanceRecordRepository;
import com.occasio.backend.repository.EventRepository;
import com.occasio.backend.repository.UserRepository;
import com.occasio.backend.security.CurrentUserProvider;
import java.util.List;
import org.junit.jupiter.api.Test;

public class WorkerPaymentServiceTest {
  @Test
  void privatePayeeOutsideOrganizerView() {
    var users = org.mockito.Mockito.mock(UserRepository.class);
    var attendance = org.mockito.Mockito.mock(AttendanceRecordRepository.class);
    var events = org.mockito.Mockito.mock(EventRepository.class);
    var mapper = org.mockito.Mockito.mock(EventMapper.class);
    var me = org.mockito.Mockito.mock(CurrentUserProvider.class);
    var u = new User();
    u.upiId = "private@example";
    var a = new WorkApplication();
    a.id = 1L;
    a.participantId = 2L;
    a.eventId = 3L;
    a.status = ApplicationStatus.ACCEPTED;
    var p = new WorkerPaymentRecord();
    p.amountPaise = 100L;
    org.mockito.Mockito.when(users.require(2)).thenReturn(u);
    org.mockito.Mockito.when(attendance.findAllByApplicationId(1L))
        .thenReturn(List.of(new AttendanceRecord()));
    org.mockito.Mockito.when(mapper.map(null))
        .thenReturn(org.mockito.Mockito.mock(EventResponse.class));
    var view = new WorkerPaymentMapper(mapper, events, users, attendance, me);
    assertNull(view.map(a, p).payTo());
    org.mockito.Mockito.when(me.is(Role.ORGANIZER)).thenReturn(true);
    assertEquals(u.upiId, view.map(a, p).payTo());
    a.status = ApplicationStatus.CANCELLED;
    assertNull(view.map(a, p).payTo());
  }
}
