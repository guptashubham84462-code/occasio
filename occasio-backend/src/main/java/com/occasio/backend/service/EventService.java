package com.occasio.backend.service;

import static com.occasio.backend.exception.BusinessException.check;
import static com.occasio.backend.exception.BusinessException.state;

import com.occasio.backend.dto.event.CreateEventRequest;
import com.occasio.backend.dto.event.EventFilterRequest;
import com.occasio.backend.dto.event.EventResponse;
import com.occasio.backend.dto.event.TicketCategoryRequest;
import com.occasio.backend.entity.EnjoyEventDetails;
import com.occasio.backend.entity.Event;
import com.occasio.backend.entity.TicketCategory;
import com.occasio.backend.entity.WorkPayEventDetails;
import com.occasio.backend.enums.EventStatus;
import com.occasio.backend.enums.EventType;
import com.occasio.backend.mapper.EventMapper;
import com.occasio.backend.repository.EnjoyEventDetailsRepository;
import com.occasio.backend.repository.EventRepository;
import com.occasio.backend.repository.TicketCategoryRepository;
import com.occasio.backend.repository.WorkPayEventDetailsRepository;
import com.occasio.backend.security.ResourceAuthorizationService;
import com.occasio.backend.util.MoneyUtils;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.ZoneId;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class EventService {
  private final EventRepository events;
  private final TicketCategoryRepository categories;
  private final WorkPayEventDetailsRepository work;
  private final EnjoyEventDetailsRepository enjoy;
  private final EventMapper mapper;
  private final ResourceAuthorizationService access;

  public EventService(
      EventRepository events,
      TicketCategoryRepository categories,
      WorkPayEventDetailsRepository work,
      EnjoyEventDetailsRepository enjoy,
      EventMapper mapper,
      ResourceAuthorizationService access) {
    this.events = events;
    this.categories = categories;
    this.work = work;
    this.enjoy = enjoy;
    this.mapper = mapper;
    this.access = access;
  }

  public static final ZoneId INDIA = ZoneId.of("Asia/Kolkata");

  public static Instant start(Event e) {
    return e.eventDate.atTime(e.eventTime).atZone(INDIA).toInstant();
  }

  public static void open(Event e, EventType type) {
    state(
        e.type == type && e.status == EventStatus.APPROVED && start(e).isAfter(Instant.now()),
        "Event unavailable");
  }

  public List<EventResponse> upcoming(EventFilterRequest filter) {
    return events.findAllByStatus(EventStatus.APPROVED).stream()
        .filter(
            e ->
                start(e).isAfter(Instant.now())
                    && (filter.type() == null || filter.type() == e.type)
                    && (filter.city() == null || filter.city().equalsIgnoreCase(e.city)))
        .sorted(Comparator.comparing(EventService::start))
        .map(mapper::map)
        .toList();
  }

  public List<EventResponse> own() {
    return events.findAllByOrganizerId(access.organizer().id).stream().map(mapper::map).toList();
  }

  public List<EventResponse> all() {
    return events.findAll().stream().map(mapper::map).toList();
  }

  public EventResponse save(Long id, CreateEventRequest r) {
    var e = id == null ? new Event() : events.lock(id);
    if (id != null) {
      access.owner(e);
      state(
          e.status == EventStatus.DRAFT || e.status == EventStatus.REJECTED,
          "Event cannot be edited");
      if (e.type != r.type()) {
        if (e.type == EventType.WORK) work.deleteById(id);
        else {
          enjoy.deleteById(id);
          categories.deleteAll(categories.findAllByEventId(id));
          categories.flush();
        }
      }
    }
    e.organizerId = access.organizer().id;
    e.type = r.type();
    e.title = r.title();
    e.eventDate = r.date();
    e.eventTime = r.time().withNano(0);
    e.venue = r.venue();
    e.city = r.city();
    e.description = r.description();
    if (r.imageUrl() != null && !r.imageUrl().isBlank()) {
      var uri = java.net.URI.create(r.imageUrl());
      check(
          uri.getHost() != null && uri.getUserInfo() == null && "https".equals(uri.getScheme()),
          "Invalid image URL");
    }
    e.imageUrl = r.imageUrl();
    e.category = e.type == EventType.ENJOY ? r.category() : null;
    e.status = EventStatus.DRAFT;
    e.note = null;
    events.save(e);
    Instant start = start(e);
    check(e.eventDate.getYear() >= 1000 && e.eventDate.getYear() < 9999, "Invalid event date");
    if (e.type == EventType.WORK) {
      check(
          r.hours() != null
              && r.price().signum() > 0
              && (r.ticketCategories() == null || r.ticketCategories().isEmpty()),
          "Work requires hours and pay");
      var w = work.findById(e.id).orElseGet(WorkPayEventDetails::new);
      w.eventId = e.id;
      w.hours = r.hours();
      w.positions = r.capacity();
      w.payPaise = MoneyUtils.paise(r.price());
      w.checkInOpensAt = start.minusSeconds(checkInEarly * 60L);
      w.checkInClosesAt =
          start.plusSeconds(
              Math.min(
                  checkInLate * 60L, r.hours().multiply(BigDecimal.valueOf(3600)).longValue()));
      w.checkOutOpensAt =
          start.plusSeconds(r.hours().multiply(BigDecimal.valueOf(3600)).longValue());
      w.checkOutClosesAt = w.checkOutOpensAt.plusSeconds(checkOutLate * 60L);
      work.save(w);
    } else {
      check(e.category != null && !e.category.isBlank(), "Category required");
      var d = enjoy.findById(e.id).orElseGet(EnjoyEventDetails::new);
      d.eventId = e.id;
      d.entryOpensAt = start.minusSeconds(entryEarly * 60L);
      d.entryClosesAt = start.plusSeconds(entryLate * 60L);
      enjoy.save(d);
      saveCategories(e.id, r);
    }
    return mapper.map(e);
  }

  private void saveCategories(long id, CreateEventRequest r) {
    var old = categories.findAllByEventId(id);
    var list = r.ticketCategories();
    if (list == null
        && (old.size() > 1 || old.size() == 1 && !old.getFirst().name.equals("General"))) {
      check(
          old.stream().mapToInt(c -> c.capacity).sum() == r.capacity(),
          "Category capacity mismatch");
      return;
    }
    if (list == null || list.isEmpty())
      list =
          List.of(
              new TicketCategoryRequest(
                  old.size() == 1 ? old.getFirst().id : null, "General", r.price(), r.capacity()));
    check(
        list.stream().mapToInt(TicketCategoryRequest::capacity).sum() == r.capacity(),
        "Category capacity mismatch");
    var keep = new HashSet<Long>();
    for (var item : list)
      if (item.id() != null)
        check(
            keep.add(item.id()) && old.stream().anyMatch(c -> c.id.equals(item.id())),
            "Invalid category");
    for (var c : old)
      if (!keep.contains(c.id)) categories.delete(c);
      else c.name = UUID.randomUUID().toString();
    categories.flush();
    for (var item : list) {
      var c = item.id() == null ? new TicketCategory() : categories.require(item.id());
      c.name = item.name().strip();
      c.pricePaise = MoneyUtils.paise(item.price());
      c.capacity = item.capacity();
      c.eventId = id;
      categories.save(c);
    }
  }

  @Value("${app.windows.entry-early-minutes:120}")
  int entryEarly;

  @Value("${app.windows.entry-late-minutes:240}")
  int entryLate;

  @Value("${app.windows.check-in-early-minutes:60}")
  int checkInEarly;

  @Value("${app.windows.check-in-late-minutes:30}")
  int checkInLate;

  @Value("${app.windows.check-out-late-minutes:120}")
  int checkOutLate;
}
