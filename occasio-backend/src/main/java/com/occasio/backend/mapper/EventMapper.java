package com.occasio.backend.mapper;

import com.occasio.backend.dto.event.EventResponse;
import com.occasio.backend.dto.event.TicketCategoryResponse;
import com.occasio.backend.entity.Event;
import com.occasio.backend.enums.EventType;
import com.occasio.backend.repository.OrganizerProfileRepository;
import com.occasio.backend.repository.TicketCategoryRepository;
import com.occasio.backend.repository.WorkPayEventDetailsRepository;
import com.occasio.backend.util.MoneyUtils;
import java.math.BigDecimal;
import org.springframework.stereotype.Component;

@Component
public class EventMapper {
  private final TicketCategoryRepository categories;
  private final WorkPayEventDetailsRepository work;
  private final OrganizerProfileRepository profiles;

  public EventMapper(
      TicketCategoryRepository categories,
      WorkPayEventDetailsRepository work,
      OrganizerProfileRepository profiles) {
    this.categories = categories;
    this.work = work;
    this.profiles = profiles;
  }

  public EventResponse map(Event e) {
    var list =
        categories.findAllByEventId(e.id).stream()
            .map(
                c ->
                    new TicketCategoryResponse(
                        c.id,
                        c.name,
                        MoneyUtils.rupees(c.pricePaise),
                        c.capacity,
                        c.capacity - c.soldCount - c.reservedCount))
            .toList();
    int capacity = list.stream().mapToInt(TicketCategoryResponse::capacity).sum(),
        left = list.stream().mapToInt(TicketCategoryResponse::seatsLeft).sum();
    BigDecimal hours = null,
        price =
            list.stream()
                .map(TicketCategoryResponse::price)
                .min(BigDecimal::compareTo)
                .orElse(BigDecimal.ZERO);
    if (e.type == EventType.WORK) {
      var w = work.require(e.id);
      capacity = w.positions;
      left = capacity - w.acceptedCount;
      hours = w.hours;
      price = MoneyUtils.rupees(w.payPaise);
    }
    return new EventResponse(
        e.id,
        e.type,
        e.title,
        e.category,
        e.eventDate,
        e.eventTime,
        e.venue,
        e.city,
        price,
        capacity,
        capacity - left,
        left,
        hours,
        e.status,
        e.note,
        e.description,
        e.imageUrl,
        profiles.require(e.organizerId).organizerName,
        list);
  }
}
