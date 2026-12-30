package com.occasio.backend.scheduler;

import com.occasio.backend.enums.PaymentStatus;
import com.occasio.backend.enums.RefundStatus;
import com.occasio.backend.repository.PaymentRepository;
import com.occasio.backend.repository.RefundRepository;
import com.occasio.backend.service.PaymentService;
import com.occasio.backend.service.RefundService;
import java.util.List;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
@org.springframework.boot.autoconfigure.condition.ConditionalOnProperty(
    name = "app.payments.enabled",
    havingValue = "true")
@org.springframework.context.annotation.Profile("!test")
public class PaymentReconciliationScheduler {
  private final PaymentRepository payments;
  private final PaymentService service;
  private final RefundRepository refunds;
  private final RefundService processor;

  public PaymentReconciliationScheduler(
      PaymentRepository payments,
      PaymentService service,
      RefundRepository refunds,
      RefundService processor) {
    this.payments = payments;
    this.service = service;
    this.refunds = refunds;
    this.processor = processor;
  }

  @Scheduled(fixedDelay = 60000, initialDelay = 30000)
  public void run() {
    for (var p : payments.findTop50ByStatusOrderByUpdatedAt(PaymentStatus.PENDING)) {
      try {
        service.reconcile(p.id);
      } catch (RuntimeException e) {
        org.slf4j.LoggerFactory.getLogger(getClass()).warn("Unable to reconcile payment {}", p.id);
      }
    }
    for (var status : List.of(RefundStatus.PENDING, RefundStatus.SUBMITTED))
      for (var r : refunds.findAllByStatus(status)) {
        try {
          processor.process(r.id);
        } catch (RuntimeException e) {
          org.slf4j.LoggerFactory.getLogger(getClass()).warn("Unable to reconcile refund {}", r.id);
        }
      }
  }
}
