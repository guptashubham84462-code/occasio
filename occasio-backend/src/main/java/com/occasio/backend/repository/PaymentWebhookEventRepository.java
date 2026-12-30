package com.occasio.backend.repository;

import com.occasio.backend.entity.PaymentWebhookEvent;
import java.util.List;

public interface PaymentWebhookEventRepository extends LockedRepository<PaymentWebhookEvent> {
  List<PaymentWebhookEvent> findAllByProviderEventId(String providerEventId);
}
