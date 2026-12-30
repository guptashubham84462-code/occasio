ALTER TABLE payments
    ADD COLUMN checkout_url VARCHAR(2048),
    ADD UNIQUE KEY uq_booking_payment (booking_id),
    ADD UNIQUE KEY uq_purchase_payment (credit_purchase_id);
ALTER TABLE refunds ADD UNIQUE KEY uq_payment_refund (payment_id);
