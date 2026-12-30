package com.occasio.backend.service;

import static com.occasio.backend.exception.BusinessException.allow;
import static com.occasio.backend.exception.BusinessException.check;
import static com.occasio.backend.exception.BusinessException.state;

import com.occasio.backend.dto.booking.BookingRequest;
import com.occasio.backend.dto.booking.BookingResponse;
import com.occasio.backend.entity.Booking;
import com.occasio.backend.entity.BookingItem;
import com.occasio.backend.enums.BookingStatus;
import com.occasio.backend.enums.EventType;
import com.occasio.backend.enums.PaymentStatus;
import com.occasio.backend.enums.Role;
import com.occasio.backend.enums.UserStatus;
import com.occasio.backend.mapper.BookingMapper;
import com.occasio.backend.repository.BookingItemRepository;
import com.occasio.backend.repository.BookingRepository;
import com.occasio.backend.repository.EventRepository;
import com.occasio.backend.repository.PaymentRepository;
import com.occasio.backend.repository.UserRepository;
import com.occasio.backend.security.CurrentUserProvider;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class BookingService {
  private final BookingRepository bookings;
  private final BookingItemRepository items;
  private final TicketInventoryService stock;
  private final TicketService tickets;
  private final EventRepository events;
  private final BookingMapper mapper;
  private final CurrentUserProvider me;
  private final UserRepository users;
  private final PaymentService payments;
  private final PaymentRepository orders;
  private final RefundService refunds;

  public BookingService(
      BookingRepository bookings,
      BookingItemRepository items,
      TicketInventoryService stock,
      TicketService tickets,
      EventRepository events,
      BookingMapper mapper,
      CurrentUserProvider me,
      UserRepository users,
      PaymentService payments,
      PaymentRepository orders,
      RefundService refunds) {
    this.bookings = bookings;
    this.items = items;
    this.stock = stock;
    this.tickets = tickets;
    this.events = events;
    this.mapper = mapper;
    this.me = me;
    this.users = users;
    this.payments = payments;
    this.orders = orders;
    this.refunds = refunds;
  }

  @Value("${app.bookings.max-tickets-per-order}")
  int maximum;

  @Value("${app.bookings.reservation-minutes}")
  int minutes;

  public List<BookingResponse> list() {
    return (me.is(Role.ADMIN) ? bookings.findAll() : bookings.findAllByParticipantId(me.id()))
        .stream().map(mapper::map).toList();
  }

  public BookingResponse book(BookingRequest r, String key) {
    check(r.quantity() >= 1 && r.quantity() <= Math.min(6, maximum), "Invalid quantity");
    var account = users.lock(me.id());
    allow(account.status == UserStatus.ACTIVE && account.emailVerified);
    long user = account.id;
    key = PaymentService.key(key);
    var old = bookings.findByParticipantIdAndIdempotencyKey(user, key);
    if (old.isPresent()) {
      var b = old.get();
      state(
          b.eventId == r.eventId()
              && b.quantity == r.quantity()
              && (r.ticketCategoryId() == null
                  || r.ticketCategoryId().equals(stock.item(b.id).ticketCategoryId)),
          "Idempotency key reused");
      return mapper.map(b);
    }
    var e = events.lock(r.eventId());
    EventService.open(e, EventType.ENJOY);
    var c = stock.reserve(r);
    var b = new Booking();
    b.participantId = user;
    b.eventId = e.id;
    b.quantity = r.quantity();
    b.reference = UUID.randomUUID().toString();
    b.totalPaise = Math.multiplyExact(c.pricePaise, r.quantity());
    b.reservationExpiresAt = Instant.now().plusSeconds(minutes * 60L);
    b.idempotencyKey = key;
    bookings.save(b);
    var i = new BookingItem();
    i.bookingId = b.id;
    i.quantity = b.quantity;
    i.ticketCategoryId = c.id;
    i.unitPricePaise = c.pricePaise;
    items.save(i);
    if (b.totalPaise == 0) tickets.confirm(b);
    else payments.create(b.id, null, b.totalPaise, b.reference);
    return mapper.map(b);
  }

  public void expire(long id) {
    var b = bookings.lock(id);
    if (b.status == BookingStatus.PENDING_PAYMENT && !b.reservationExpiresAt.isAfter(Instant.now()))
      tickets.cancel(b);
  }

  public void cancelEvent(long event) {
    for (var b : bookings.findAllByEventId(event)) {
      if (b.status == BookingStatus.CONFIRMED || b.status == BookingStatus.PENDING_PAYMENT) {
        tickets.cancel(b);
        for (var p : orders.findAllByBookingId(b.id))
          if (p.status == PaymentStatus.PAID) refunds.queue(p, "Event cancelled");
      }
    }
  }
}
