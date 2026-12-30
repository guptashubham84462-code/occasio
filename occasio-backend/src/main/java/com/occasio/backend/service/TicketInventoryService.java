package com.occasio.backend.service;

import static com.occasio.backend.exception.BusinessException.check;
import static com.occasio.backend.exception.BusinessException.state;

import com.occasio.backend.dto.booking.BookingRequest;
import com.occasio.backend.entity.Booking;
import com.occasio.backend.entity.BookingItem;
import com.occasio.backend.entity.TicketCategory;
import com.occasio.backend.enums.BookingStatus;
import com.occasio.backend.repository.BookingItemRepository;
import com.occasio.backend.repository.TicketCategoryRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class TicketInventoryService {
  private final TicketCategoryRepository categories;
  private final BookingItemRepository items;

  public TicketInventoryService(TicketCategoryRepository categories, BookingItemRepository items) {
    this.categories = categories;
    this.items = items;
  }

  public TicketCategory reserve(BookingRequest r) {
    var list = categories.findAllByEventId(r.eventId());
    check(r.ticketCategoryId() != null || list.size() == 1, "Choose a category");
    var c =
        categories.lock(r.ticketCategoryId() == null ? list.getFirst().id : r.ticketCategoryId());
    check(c.eventId == r.eventId(), "Unknown category");
    state(c.capacity - c.reservedCount - c.soldCount >= r.quantity(), "Insufficient tickets");
    c.reservedCount += r.quantity();
    return c;
  }

  public BookingItem item(long id) {
    return items.findAllByBookingId(id).getFirst();
  }

  public BookingItem release(Booking b, boolean sell) {
    var i = item(b.id);
    var c = categories.lock(i.ticketCategoryId);
    if (b.status == BookingStatus.CONFIRMED) c.soldCount -= i.quantity;
    else c.reservedCount -= i.quantity;
    if (sell) c.soldCount += i.quantity;
    return i;
  }
}
