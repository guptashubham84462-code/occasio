package com.occasio.backend.service;

import static com.occasio.backend.exception.BusinessException.allow;
import static com.occasio.backend.exception.BusinessException.check;
import static com.occasio.backend.exception.BusinessException.state;

import com.occasio.backend.dto.credit.CreditPurchaseResponse;
import com.occasio.backend.dto.payment.PaymentResponse;
import com.occasio.backend.entity.CreditPurchase;
import com.occasio.backend.entity.Payment;
import com.occasio.backend.enums.BookingStatus;
import com.occasio.backend.enums.EventStatus;
import com.occasio.backend.enums.PaymentPurpose;
import com.occasio.backend.enums.PaymentStatus;
import com.occasio.backend.enums.VerificationStatus;
import com.occasio.backend.exception.PaymentException;
import com.occasio.backend.integration.razorpay.RazorpayClientAdapter;
import com.occasio.backend.mapper.PaymentMapper;
import com.occasio.backend.repository.BookingRepository;
import com.occasio.backend.repository.CreditPurchaseRepository;
import com.occasio.backend.repository.EventRepository;
import com.occasio.backend.repository.PaymentRepository;
import com.occasio.backend.security.ResourceAuthorizationService;
import java.time.Instant;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class PaymentService {
  private final PaymentRepository payments;
  private final RazorpayClientAdapter gateway;
  private final CreditPurchaseRepository purchases;
  private final OrganizerService organizers;
  private final CreditService credits;
  private final BookingRepository bookings;
  private final EventRepository events;
  private final TicketService tickets;
  private final RefundService refunds;
  private final PaymentMapper mapper;
  private final ResourceAuthorizationService access;

  public PaymentService(
      PaymentRepository payments,
      RazorpayClientAdapter gateway,
      CreditPurchaseRepository purchases,
      OrganizerService organizers,
      CreditService credits,
      BookingRepository bookings,
      EventRepository events,
      TicketService tickets,
      RefundService refunds,
      PaymentMapper mapper,
      ResourceAuthorizationService access) {
    this.payments = payments;
    this.gateway = gateway;
    this.purchases = purchases;
    this.organizers = organizers;
    this.credits = credits;
    this.bookings = bookings;
    this.events = events;
    this.tickets = tickets;
    this.refunds = refunds;
    this.mapper = mapper;
    this.access = access;
  }

  @Value("${app.credits.pack-price-paise}")
  long price;

  @Value("${app.credits.pack-size}")
  int size;

  public static String key(String key) {
    if (key == null) return UUID.randomUUID().toString();
    check(key.matches("[a-zA-Z0-9_-]{1,100}"), "Invalid idempotency key");
    return key;
  }

  public Payment create(Long booking, Long purchase, long amount, String reference) {
    var link = gateway.create(amount, reference);
    var p = new Payment();
    p.amountPaise = amount;
    p.bookingId = booking;
    p.creditPurchaseId = purchase;
    p.purpose = booking == null ? PaymentPurpose.CREDIT_PURCHASE : PaymentPurpose.TICKET_BOOKING;
    p.gatewayOrderId = link.id();
    p.checkoutUrl = link.paymentUrl();
    return payments.save(p);
  }

  public CreditPurchaseResponse purchase(String key) {
    var org = organizers.lock();
    allow(org.verificationStatus == VerificationStatus.VERIFIED);
    key = key(key);
    var old = purchases.findByOrganizerIdAndIdempotencyKey(org.id, key);
    if (old.isPresent()) {
      var c = old.get();
      return mapper.purchase(c, payments.findAllByCreditPurchaseId(c.id).getFirst());
    }
    var c = new CreditPurchase();
    c.organizerId = org.id;
    c.credits = size;
    c.amountPaise = price;
    c.packCode = "STANDARD";
    c.idempotencyKey = key;
    purchases.save(c);
    return mapper.purchase(c, create(null, c.id, price, UUID.randomUUID().toString()));
  }

  public PaymentResponse verify(long id) {
    var p = payments.lock(id);
    if (p.bookingId != null) access.participant(bookings.require(p.bookingId).participantId);
    else allow(access.organizer().id.equals(purchases.require(p.creditPurchaseId).organizerId));
    reconcile(id);
    return mapper.map(p);
  }

  // Both the webhook and scheduled recovery use this locked settlement path.
  public void reconcile(long id) {
    var p = payments.lock(id);
    if (p.status != PaymentStatus.PENDING) return;
    var link = gateway.link(p.gatewayOrderId);
    state(
        p.gatewayOrderId.equals(link.path("id").asText())
            && link.path("amount").asLong() == p.amountPaise
            && "INR".equals(link.path("currency").asText()),
        "Checkout mismatch");
    String status = link.path("status").asText();
    p.updatedAt = Instant.now();
    if (status.equals("expired") || status.equals("cancelled")) {
      p.status = PaymentStatus.EXPIRED;
      if (p.creditPurchaseId != null)
        purchases.lock(p.creditPurchaseId).status = PaymentStatus.EXPIRED;
      return;
    }
    if (!status.equals("paid")) return;
    state(link.path("amount_paid").asLong() == p.amountPaise, "Partial payment");
    String captured = null;
    for (var item : link.path("payments")) {
      String candidate = item.path("payment_id").asText(item.path("id").asText());
      var data = gateway.payment(candidate);
      if (candidate.equals(data.path("id").asText())
          && "captured".equals(data.path("status").asText())
          && data.path("captured").asBoolean()
          && data.path("amount").asLong() == p.amountPaise
          && "INR".equals(data.path("currency").asText())
          && data.path("amount_refunded").asLong() == 0) {
        captured = candidate;
        break;
      }
    }
    if (captured == null) throw new PaymentException();
    p.gatewayPaymentId = captured;
    p.status = PaymentStatus.PAID;
    p.verifiedAt = Instant.now();
    p.checkoutUrl = null;
    if (p.creditPurchaseId != null) credits.grant(purchases.lock(p.creditPurchaseId));
    else {
      var b = bookings.lock(p.bookingId);
      var e = events.lock(b.eventId);
      if (b.status == BookingStatus.PENDING_PAYMENT
          && b.reservationExpiresAt.isAfter(Instant.now())
          && e.status == EventStatus.APPROVED
          && EventService.start(e).isAfter(Instant.now())) tickets.confirm(b);
      else {
        if (b.status == BookingStatus.PENDING_PAYMENT) tickets.cancel(b);
        refunds.queue(p, "Booking no longer available");
      }
    }
  }
}
