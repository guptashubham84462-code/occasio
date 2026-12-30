CREATE TABLE ticket_categories (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    event_id BIGINT NOT NULL,
    name VARCHAR(100) NOT NULL,
    price_paise BIGINT NOT NULL,
    capacity INT NOT NULL,
    reserved_count INT NOT NULL DEFAULT 0,
    sold_count INT NOT NULL DEFAULT 0,
    version BIGINT NOT NULL DEFAULT 0,
    UNIQUE (event_id, name),
    FOREIGN KEY (event_id) REFERENCES events(id),
    CHECK (price_paise >= 0),
    CHECK (capacity > 0 AND reserved_count >= 0 AND sold_count >= 0 AND reserved_count + sold_count <= capacity)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE bookings (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    participant_id BIGINT NOT NULL,
    event_id BIGINT NOT NULL,
    reference VARCHAR(64) NOT NULL UNIQUE,
    quantity INT NOT NULL,
    total_paise BIGINT NOT NULL,
    currency CHAR(3) NOT NULL DEFAULT 'INR',
    status VARCHAR(24) NOT NULL DEFAULT 'PENDING_PAYMENT',
    reservation_expires_at DATETIME(6) NOT NULL,
    idempotency_key VARCHAR(100) NOT NULL,
    version BIGINT NOT NULL DEFAULT 0,
    created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    UNIQUE (participant_id, idempotency_key),
    FOREIGN KEY (participant_id) REFERENCES users(id),
    FOREIGN KEY (event_id) REFERENCES events(id),
    CHECK (quantity > 0 AND quantity <= 6 AND total_paise >= 0),
    CHECK (status IN ('PENDING_PAYMENT','CONFIRMED','PAYMENT_FAILED','EXPIRED','CANCELLED'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE booking_items (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    booking_id BIGINT NOT NULL,
    ticket_category_id BIGINT NOT NULL,
    quantity INT NOT NULL,
    unit_price_paise BIGINT NOT NULL,
    UNIQUE (booking_id, ticket_category_id),
    FOREIGN KEY (booking_id) REFERENCES bookings(id),
    FOREIGN KEY (ticket_category_id) REFERENCES ticket_categories(id),
    CHECK (quantity > 0 AND unit_price_paise >= 0)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE tickets (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    booking_item_id BIGINT NOT NULL,
    ticket_number INT NOT NULL,
    credential_hash CHAR(64) NOT NULL UNIQUE,
    credential_ciphertext VARBINARY(512),
    status VARCHAR(24) NOT NULL DEFAULT 'ISSUED',
    used_at DATETIME(6),
    created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    version BIGINT NOT NULL DEFAULT 0,
    UNIQUE (booking_item_id, ticket_number),
    FOREIGN KEY (booking_item_id) REFERENCES booking_items(id),
    CHECK (ticket_number > 0),
    CHECK (status IN ('ISSUED','USED','CANCELLED','EXPIRED'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
