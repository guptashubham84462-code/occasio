CREATE TABLE work_applications (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    event_id BIGINT NOT NULL,
    participant_id BIGINT NOT NULL,
    skills VARCHAR(1500) NOT NULL,
    agreed_pay_paise BIGINT NOT NULL,
    agreed_hours DECIMAL(5,2) NOT NULL,
    status VARCHAR(24) NOT NULL DEFAULT 'PENDING',
    decided_by BIGINT,
    decided_at DATETIME(6),
    version BIGINT NOT NULL DEFAULT 0,
    created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    UNIQUE (event_id, participant_id),
    FOREIGN KEY (event_id) REFERENCES events(id),
    FOREIGN KEY (participant_id) REFERENCES users(id),
    FOREIGN KEY (decided_by) REFERENCES users(id),
    CHECK (agreed_pay_paise >= 0 AND agreed_hours > 0),
    CHECK (status IN ('PENDING','ACCEPTED','REJECTED','WITHDRAWN','CANCELLED'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE work_passes (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    application_id BIGINT NOT NULL UNIQUE,
    credential_hash CHAR(64) NOT NULL UNIQUE,
    credential_ciphertext VARBINARY(512),
    status VARCHAR(24) NOT NULL DEFAULT 'ACTIVE',
    created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    FOREIGN KEY (application_id) REFERENCES work_applications(id),
    CHECK (status IN ('ACTIVE','COMPLETED','CANCELLED','EXPIRED'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
