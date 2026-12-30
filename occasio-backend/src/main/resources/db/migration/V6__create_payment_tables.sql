CREATE TABLE payments (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    booking_id BIGINT,
    credit_purchase_id BIGINT,
    purpose VARCHAR(24) NOT NULL,
    gateway_order_id VARCHAR(128) NOT NULL UNIQUE,
    gateway_payment_id VARCHAR(128) UNIQUE,
    amount_paise BIGINT NOT NULL,
    currency CHAR(3) NOT NULL DEFAULT 'INR',
    status VARCHAR(24) NOT NULL DEFAULT 'PENDING',
    verified_at DATETIME(6),
    version BIGINT NOT NULL DEFAULT 0,
    created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    FOREIGN KEY (booking_id) REFERENCES bookings(id),
    FOREIGN KEY (credit_purchase_id) REFERENCES credit_purchases(id),
    CHECK (amount_paise >= 0),
    CHECK ((purpose = 'TICKET_BOOKING' AND booking_id IS NOT NULL AND credit_purchase_id IS NULL)
        OR (purpose = 'CREDIT_PURCHASE' AND booking_id IS NULL AND credit_purchase_id IS NOT NULL))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE payment_webhook_events (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    provider_event_id VARCHAR(160) NOT NULL UNIQUE,
    event_type VARCHAR(100) NOT NULL,
    payload_sha256 CHAR(64) NOT NULL,
    processing_status VARCHAR(24) NOT NULL,
    received_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    processed_at DATETIME(6),
    attempt_count INT NOT NULL DEFAULT 0,
    last_error_code VARCHAR(80),
    CHECK (attempt_count >= 0)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE refunds (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    payment_id BIGINT NOT NULL,
    gateway_refund_id VARCHAR(128) UNIQUE,
    idempotency_key VARCHAR(100) NOT NULL UNIQUE,
    amount_paise BIGINT NOT NULL,
    status VARCHAR(24) NOT NULL DEFAULT 'PENDING',
    reason VARCHAR(500) NOT NULL,
    created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    FOREIGN KEY (payment_id) REFERENCES payments(id),
    CHECK (amount_paise > 0)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
