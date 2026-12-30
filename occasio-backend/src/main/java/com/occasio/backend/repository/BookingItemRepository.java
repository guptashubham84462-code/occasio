package com.occasio.backend.repository;

import com.occasio.backend.entity.BookingItem;
import java.util.List;

public interface BookingItemRepository extends LockedRepository<BookingItem> {
  List<BookingItem> findAllByBookingId(Long bookingId);
}
