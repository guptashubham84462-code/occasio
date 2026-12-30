CREATE TABLE worker_payment_records (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    application_id BIGINT NOT NULL UNIQUE,
    amount_paise BIGINT NOT NULL,
    status VARCHAR(24) NOT NULL DEFAULT 'PENDING',
    source VARCHAR(32) NOT NULL DEFAULT 'ORGANIZER_REPORTED',
    reference VARCHAR(160),
    reported_by BIGINT,
    reported_at DATETIME(6),
    version BIGINT NOT NULL DEFAULT 0,
    created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    FOREIGN KEY (application_id) REFERENCES work_applications(id),
    FOREIGN KEY (reported_by) REFERENCES users(id),
    CHECK (amount_paise >= 0),
    CHECK (status IN ('PENDING','PAID','DISPUTED','CANCELLED'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE payment_disputes (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    worker_payment_id BIGINT NOT NULL,
    raised_by BIGINT NOT NULL,
    description TEXT NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'OPEN',
    open_payment_id BIGINT GENERATED ALWAYS AS
      (CASE WHEN status = 'OPEN' THEN worker_payment_id ELSE NULL END) STORED,
    created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    resolved_at DATETIME(6),
    UNIQUE (open_payment_id),
    FOREIGN KEY (worker_payment_id) REFERENCES worker_payment_records(id),
    FOREIGN KEY (raised_by) REFERENCES users(id),
    CHECK (status IN ('OPEN','RESOLVED'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE dispute_decisions (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    dispute_id BIGINT NOT NULL UNIQUE,
    admin_id BIGINT NOT NULL,
    outcome VARCHAR(24) NOT NULL,
    note TEXT NOT NULL,
    created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    FOREIGN KEY (dispute_id) REFERENCES payment_disputes(id),
    FOREIGN KEY (admin_id) REFERENCES users(id),
    CHECK (outcome IN ('PENDING','PAID','CANCELLED'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
