CREATE TABLE credit_purchases (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    organizer_id BIGINT NOT NULL,
    pack_code VARCHAR(40) NOT NULL,
    credits INT NOT NULL,
    amount_paise BIGINT NOT NULL,
    currency CHAR(3) NOT NULL DEFAULT 'INR',
    status VARCHAR(24) NOT NULL DEFAULT 'PENDING',
    idempotency_key VARCHAR(100) NOT NULL,
    created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    UNIQUE (organizer_id, idempotency_key),
    FOREIGN KEY (organizer_id) REFERENCES organizer_profiles(id),
    CHECK (credits > 0 AND amount_paise > 0)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE credit_reservations (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    organizer_id BIGINT NOT NULL,
    event_id BIGINT NOT NULL UNIQUE,
    status VARCHAR(24) NOT NULL DEFAULT 'RESERVED',
    created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    FOREIGN KEY (organizer_id) REFERENCES organizer_profiles(id),
    FOREIGN KEY (event_id) REFERENCES events(id),
    CHECK (status IN ('RESERVED','CONSUMED','RELEASED'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE credit_ledger (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    organizer_id BIGINT NOT NULL,
    purchase_id BIGINT,
    event_id BIGINT,
    actor_id BIGINT,
    transaction_type VARCHAR(24) NOT NULL,
    credit_change INT NOT NULL,
    description VARCHAR(500) NOT NULL,
    operation_key VARCHAR(120) NOT NULL UNIQUE,
    created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    FOREIGN KEY (organizer_id) REFERENCES organizer_profiles(id),
    FOREIGN KEY (purchase_id) REFERENCES credit_purchases(id),
    FOREIGN KEY (event_id) REFERENCES events(id),
    FOREIGN KEY (actor_id) REFERENCES users(id),
    CHECK (credit_change <> 0)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
