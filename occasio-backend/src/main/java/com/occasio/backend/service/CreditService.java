package com.occasio.backend.service;

import static com.occasio.backend.exception.BusinessException.allow;
import static com.occasio.backend.exception.BusinessException.state;

import com.occasio.backend.dto.credit.CreditBalanceResponse;
import com.occasio.backend.dto.credit.CreditLedgerResponse;
import com.occasio.backend.entity.CreditLedger;
import com.occasio.backend.entity.CreditPurchase;
import com.occasio.backend.entity.CreditReservation;
import com.occasio.backend.entity.Event;
import com.occasio.backend.entity.OrganizerProfile;
import com.occasio.backend.enums.CreditReservationStatus;
import com.occasio.backend.enums.CreditTransactionType;
import com.occasio.backend.enums.NotificationType;
import com.occasio.backend.enums.PaymentStatus;
import com.occasio.backend.enums.VerificationStatus;
import com.occasio.backend.mapper.CreditMapper;
import com.occasio.backend.repository.CreditLedgerRepository;
import com.occasio.backend.repository.CreditReservationRepository;
import com.occasio.backend.repository.OrganizerProfileRepository;
import com.occasio.backend.security.ResourceAuthorizationService;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class CreditService {
  private final CreditLedgerRepository ledger;
  private final CreditReservationRepository holds;
  private final OrganizerProfileRepository profiles;
  private final ResourceAuthorizationService access;
  private final CreditMapper mapper;
  private final NotificationService notes;

  public CreditService(
      CreditLedgerRepository ledger,
      CreditReservationRepository holds,
      OrganizerProfileRepository profiles,
      ResourceAuthorizationService access,
      CreditMapper mapper,
      NotificationService notes) {
    this.ledger = ledger;
    this.holds = holds;
    this.profiles = profiles;
    this.access = access;
    this.mapper = mapper;
    this.notes = notes;
  } // The stored balance is reduced only on approval. Pending reviews hold spendable credits.

  public long available(OrganizerProfile p) {
    return p.creditBalance
        - holds.countByOrganizerIdAndStatus(p.id, CreditReservationStatus.RESERVED);
  }

  public CreditBalanceResponse balance() {
    var p = access.organizer();
    return new CreditBalanceResponse(
        available(p), ledger.findAllByOrganizerId(p.id).stream().map(mapper::map).toList());
  }

  public List<CreditLedgerResponse> history() {
    return ledger.findAll().stream().map(mapper::map).toList();
  }

  public void reserve(Event e) {
    var p = profiles.lock(e.organizerId);
    allow(p.verificationStatus == VerificationStatus.VERIFIED);
    state(available(p) > 0, "No credits available");
    var h = holds.findAllByEventId(e.id).stream().findFirst().orElseGet(CreditReservation::new);
    h.organizerId = p.id;
    h.eventId = e.id;
    h.status = CreditReservationStatus.RESERVED;
    holds.save(h);
  }

  public void settle(Event e, boolean approve, long actor) {
    var p = profiles.lock(e.organizerId);
    var h = holds.findAllByEventId(e.id).getFirst();
    state(h.status == CreditReservationStatus.RESERVED, "Credit not reserved");
    h.status = approve ? CreditReservationStatus.CONSUMED : CreditReservationStatus.RELEASED;
    if (approve) {
      allow(p.verificationStatus == VerificationStatus.VERIFIED);
      change(p, -1, e.id, null, actor);
    }
  }

  public void grant(CreditPurchase order) {
    var p = profiles.lock(order.organizerId);
    state(order.status == PaymentStatus.PENDING, "Purchase settled");
    order.status = PaymentStatus.PAID;
    change(p, order.credits, null, order.id, p.userId);
  }

  private void change(OrganizerProfile p, int delta, Long event, Long purchase, long actor) {
    p.creditBalance = Math.addExact(p.creditBalance, delta);
    var l = new CreditLedger();
    l.organizerId = p.id;
    l.actorId = actor;
    l.creditChange = delta;
    l.eventId = event;
    l.purchaseId = purchase;
    l.transactionType =
        event == null ? CreditTransactionType.PURCHASE : CreditTransactionType.APPROVAL;
    l.operationKey = l.transactionType + ":" + (event == null ? purchase : event);
    l.description = event == null ? "Credit purchase" : "Event approval #" + event;
    ledger.save(l);
    notes.notify(p.userId, NotificationType.PAYMENT, l.description);
  }
}
