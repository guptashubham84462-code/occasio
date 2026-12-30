CREATE TABLE events (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    organizer_id BIGINT NOT NULL,
    type VARCHAR(12) NOT NULL,
    title VARCHAR(200) NOT NULL,
    description TEXT NOT NULL,
    category VARCHAR(80),
    event_date DATE NOT NULL,
    event_time TIME NOT NULL,
    zone_id VARCHAR(64) NOT NULL DEFAULT 'Asia/Kolkata',
    venue VARCHAR(255) NOT NULL,
    city VARCHAR(100) NOT NULL,
    status VARCHAR(24) NOT NULL DEFAULT 'DRAFT',
    note VARCHAR(1000),
    image_url VARCHAR(2048),
    image_file_id BIGINT,
    reviewed_by BIGINT,
    reviewed_at DATETIME(6),
    version BIGINT NOT NULL DEFAULT 0,
    created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    FOREIGN KEY (organizer_id) REFERENCES organizer_profiles(id),
    FOREIGN KEY (image_file_id) REFERENCES file_metadata(id),
    FOREIGN KEY (reviewed_by) REFERENCES users(id),
    CHECK (type IN ('ENJOY','WORK')),
    CHECK (status IN ('DRAFT','PENDING_APPROVAL','APPROVED','REJECTED','CANCELLED','COMPLETED'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE enjoy_event_details (
    event_id BIGINT PRIMARY KEY,
    entry_opens_at DATETIME(6),
    entry_closes_at DATETIME(6),
    FOREIGN KEY (event_id) REFERENCES events(id),
    CHECK (entry_closes_at IS NULL OR entry_opens_at IS NULL OR entry_closes_at > entry_opens_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE work_pay_event_details (
    event_id BIGINT PRIMARY KEY,
    positions INT NOT NULL,
    accepted_count INT NOT NULL DEFAULT 0,
    pay_paise BIGINT NOT NULL,
    hours DECIMAL(5,2) NOT NULL,
    skills_required VARCHAR(1000),
    check_in_opens_at DATETIME(6),
    check_in_closes_at DATETIME(6),
    check_out_opens_at DATETIME(6),
    check_out_closes_at DATETIME(6),
    version BIGINT NOT NULL DEFAULT 0,
    FOREIGN KEY (event_id) REFERENCES events(id),
    CHECK (positions > 0 AND accepted_count >= 0 AND accepted_count <= positions),
    CHECK (pay_paise >= 0 AND hours > 0),
    CHECK (check_in_closes_at IS NULL OR check_in_opens_at IS NULL OR check_in_closes_at >= check_in_opens_at),
    CHECK (check_out_closes_at IS NULL OR check_out_opens_at IS NULL OR check_out_closes_at >= check_out_opens_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
