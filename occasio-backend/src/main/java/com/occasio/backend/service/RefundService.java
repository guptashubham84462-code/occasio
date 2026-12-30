package com.occasio.backend.service;

import static com.occasio.backend.exception.BusinessException.state;

import com.occasio.backend.dto.payment.RefundResponse;
import com.occasio.backend.entity.Payment;
import com.occasio.backend.entity.Refund;
import com.occasio.backend.enums.PaymentStatus;
import com.occasio.backend.enums.RefundStatus;
import com.occasio.backend.integration.razorpay.RazorpayClientAdapter;
import com.occasio.backend.repository.PaymentRepository;
import com.occasio.backend.repository.RefundRepository;
import com.occasio.backend.util.MoneyUtils;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class RefundService {
  private final RefundRepository refunds;
  private final PaymentRepository payments;
  private final RazorpayClientAdapter gateway;

  public RefundService(
      RefundRepository refunds, PaymentRepository payments, RazorpayClientAdapter gateway) {
    this.refunds = refunds;
    this.payments = payments;
    this.gateway = gateway;
  }

  public void queue(Payment p, String reason) {
    state(p.status == PaymentStatus.PAID, "Not captured");
    var r = new Refund();
    r.paymentId = p.id;
    r.reason = reason;
    r.amountPaise = p.amountPaise;
    r.idempotencyKey = UUID.randomUUID().toString();
    refunds.save(r);
    p.status = PaymentStatus.REFUND_PENDING;
  }

  public void process(long id) {
    var r = refunds.lock(id);
    if (r.status != RefundStatus.PENDING && r.status != RefundStatus.SUBMITTED) return;
    var p = payments.lock(r.paymentId);
    var data = gateway.refund(p, r);
    state(
        data.path("amount").asLong() == r.amountPaise
            && p.gatewayPaymentId.equals(data.path("payment_id").asText()),
        "Refund mismatch");
    r.gatewayRefundId = data.required("id").asText();
    r.status =
        switch (data.path("status").asText()) {
          case "processed" -> RefundStatus.PROCESSED;
          case "failed" -> RefundStatus.FAILED;
          default -> RefundStatus.SUBMITTED;
        };
    if (r.status == RefundStatus.PROCESSED) p.status = PaymentStatus.REFUNDED;
  }

  public List<RefundResponse> list() {
    return refunds.findAll().stream()
        .map(r -> new RefundResponse(r.id, r.status, MoneyUtils.rupees(r.amountPaise)))
        .toList();
  }
}
