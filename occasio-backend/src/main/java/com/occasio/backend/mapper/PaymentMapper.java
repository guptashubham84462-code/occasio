package com.occasio.backend.mapper;

import com.occasio.backend.dto.credit.CreditPurchaseResponse;
import com.occasio.backend.dto.payment.PaymentResponse;
import com.occasio.backend.entity.CreditPurchase;
import com.occasio.backend.entity.Payment;
import com.occasio.backend.enums.PaymentStatus;
import com.occasio.backend.util.MoneyUtils;
import org.springframework.stereotype.Component;

@Component
public class PaymentMapper {
  public PaymentMapper() {}

  public PaymentResponse map(Payment p) {
    return new PaymentResponse(
        p.id,
        p.status,
        MoneyUtils.rupees(p.amountPaise),
        p.status == PaymentStatus.PENDING ? p.checkoutUrl : null);
  }

  public CreditPurchaseResponse purchase(CreditPurchase c, Payment p) {
    return new CreditPurchaseResponse(
        c.id, p.status == PaymentStatus.PENDING ? p.checkoutUrl : null, p.status);
  }
}
