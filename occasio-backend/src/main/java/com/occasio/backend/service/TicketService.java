package com.occasio.backend.service;

import static com.occasio.backend.exception.BusinessException.state;

import com.occasio.backend.dto.ticket.TicketResponse;
import com.occasio.backend.entity.Booking;
import com.occasio.backend.entity.Ticket;
import com.occasio.backend.enums.BookingStatus;
import com.occasio.backend.enums.NotificationType;
import com.occasio.backend.enums.TicketStatus;
import com.occasio.backend.mapper.TicketMapper;
import com.occasio.backend.repository.BookingRepository;
import com.occasio.backend.repository.TicketRepository;
import com.occasio.backend.security.ResourceAuthorizationService;
import com.occasio.backend.util.QrCodeGenerator;
import com.occasio.backend.util.SecureTokenGenerator;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class TicketService {
  private final TicketRepository tickets;
  private final TicketInventoryService stock;
  private final TicketMapper mapper;
  private final QrCodeGenerator qr;
  private final NotificationService notes;
  private final BookingRepository bookings;
  private final ResourceAuthorizationService access;

  public TicketService(
      TicketRepository tickets,
      TicketInventoryService stock,
      TicketMapper mapper,
      QrCodeGenerator qr,
      NotificationService notes,
      BookingRepository bookings,
      ResourceAuthorizationService access) {
    this.tickets = tickets;
    this.stock = stock;
    this.mapper = mapper;
    this.qr = qr;
    this.notes = notes;
    this.bookings = bookings;
    this.access = access;
  }

  public List<TicketResponse> list(long id) {
    var b = bookings.require(id);
    access.participant(b.participantId);
    return forBooking(b);
  }

  public List<TicketResponse> forBooking(Booking b) {
    return tickets.findAllByBookingItemId(stock.item(b.id).id).stream()
        .map(t -> mapper.map(t, b))
        .toList();
  }

  public void confirm(Booking b) {
    state(b.status == BookingStatus.PENDING_PAYMENT, "Already settled");
    var item = stock.release(b, true);
    b.status = BookingStatus.CONFIRMED;
    for (int i = 1; i <= b.quantity; i++) {
      var t = new Ticket();
      t.bookingItemId = item.id;
      t.ticketNumber = i;
      String code = SecureTokenGenerator.token();
      t.credentialHash = SecureTokenGenerator.hash(code);
      t.credentialCiphertext = qr.encrypt(code);
      tickets.save(t);
    }
    notes.notify(b.participantId, NotificationType.BOOKING, "Booking confirmed");
  }

  public void cancel(Booking b) {
    var i = stock.release(b, false);
    for (var t : tickets.findAllByBookingItemId(i.id)) {
      t.status = TicketStatus.CANCELLED;
      t.credentialCiphertext = null;
    }
    b.status = BookingStatus.CANCELLED;
    notes.notify(b.participantId, NotificationType.BOOKING, "Booking cancelled");
  }
}
