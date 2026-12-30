package com.occasio.backend.mapper;

import com.occasio.backend.dto.booking.BookingResponse;
import com.occasio.backend.dto.ticket.TicketResponse;
import com.occasio.backend.entity.Booking;
import com.occasio.backend.enums.BookingStatus;
import com.occasio.backend.enums.PaymentStatus;
import com.occasio.backend.enums.Role;
import com.occasio.backend.repository.EventRepository;
import com.occasio.backend.repository.PaymentRepository;
import com.occasio.backend.repository.UserRepository;
import com.occasio.backend.security.CurrentUserProvider;
import com.occasio.backend.service.TicketService;
import com.occasio.backend.util.MoneyUtils;
import java.util.Objects;
import org.springframework.stereotype.Component;

@Component
public class BookingMapper {
  private final TicketService tickets;
  private final EventRepository events;
  private final EventMapper mapper;
  private final UserRepository users;
  private final PaymentRepository payments;
  private final CurrentUserProvider me;

  public BookingMapper(
      TicketService tickets,
      EventRepository events,
      EventMapper mapper,
      UserRepository users,
      PaymentRepository payments,
      CurrentUserProvider me) {
    this.tickets = tickets;
    this.events = events;
    this.mapper = mapper;
    this.users = users;
    this.payments = payments;
    this.me = me;
  }

  public BookingResponse map(Booking b) {
    var list = tickets.forBooking(b);
    var single = list.size() == 1 ? list.getFirst() : null;
    String url =
        b.status == BookingStatus.PENDING_PAYMENT && me.is(Role.PARTICIPANT)
            ? payments.findAllByBookingId(b.id).stream()
                .filter(p -> p.status == PaymentStatus.PENDING)
                .map(p -> p.checkoutUrl)
                .filter(Objects::nonNull)
                .findFirst()
                .orElse(null)
            : null;
    return new BookingResponse(
        b.id,
        mapper.map(events.require(b.eventId)),
        users.require(b.participantId).name,
        b.quantity,
        MoneyUtils.rupees(b.totalPaise),
        b.status,
        single == null ? null : single.code(),
        !list.isEmpty() && list.stream().allMatch(TicketResponse::used),
        single == null ? null : single.qrImage(),
        list,
        url);
  }
}
