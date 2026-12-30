package com.occasio.backend.mapper;

import com.occasio.backend.dto.ticket.TicketResponse;
import com.occasio.backend.entity.Booking;
import com.occasio.backend.entity.Ticket;
import com.occasio.backend.enums.BookingStatus;
import com.occasio.backend.enums.Role;
import com.occasio.backend.enums.TicketStatus;
import com.occasio.backend.security.CurrentUserProvider;
import com.occasio.backend.util.QrCodeGenerator;
import org.springframework.stereotype.Component;

@Component
public class TicketMapper {
  private final QrCodeGenerator qr;
  private final CurrentUserProvider me;

  public TicketMapper(QrCodeGenerator qr, CurrentUserProvider me) {
    this.qr = qr;
    this.me = me;
  }

  public TicketResponse map(Ticket t, Booking b) {
    String code =
        me.is(Role.PARTICIPANT)
                && me.id() == b.participantId
                && b.status == BookingStatus.CONFIRMED
                && t.status == TicketStatus.ISSUED
            ? qr.decrypt(t.credentialCiphertext)
            : null;
    return new TicketResponse(
        t.id, t.status, t.usedAt != null, code, code == null ? null : qr.image(code));
  }
}
