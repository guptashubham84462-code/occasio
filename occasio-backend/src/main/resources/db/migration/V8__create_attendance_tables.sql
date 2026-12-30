CREATE TABLE attendance_records (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    application_id BIGINT NOT NULL UNIQUE,
    status VARCHAR(24) NOT NULL DEFAULT 'NOT_CHECKED_IN',
    check_in_at DATETIME(6),
    check_out_at DATETIME(6),
    version BIGINT NOT NULL DEFAULT 0,
    created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    FOREIGN KEY (application_id) REFERENCES work_applications(id),
    CHECK (status IN ('NOT_CHECKED_IN','CHECKED_IN','COMPLETED','ABSENT')),
    CHECK (check_out_at IS NULL OR (check_in_at IS NOT NULL AND check_out_at >= check_in_at))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE attendance_scan_logs (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    organizer_id BIGINT NOT NULL,
    actor_id BIGINT NOT NULL,
    event_id BIGINT,
    ticket_id BIGINT,
    work_pass_id BIGINT,
    result VARCHAR(24) NOT NULL,
    reason_code VARCHAR(60) NOT NULL,
    manual_reason VARCHAR(500),
    created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    FOREIGN KEY (organizer_id) REFERENCES organizer_profiles(id),
    FOREIGN KEY (actor_id) REFERENCES users(id),
    FOREIGN KEY (event_id) REFERENCES events(id),
    FOREIGN KEY (ticket_id) REFERENCES tickets(id),
    FOREIGN KEY (work_pass_id) REFERENCES work_passes(id),
    CHECK (ticket_id IS NULL OR work_pass_id IS NULL)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE manual_attendance_actions (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    attendance_id BIGINT NOT NULL,
    actor_id BIGINT NOT NULL,
    prior_status VARCHAR(24) NOT NULL,
    new_status VARCHAR(24) NOT NULL,
    reason VARCHAR(500) NOT NULL,
    created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    FOREIGN KEY (attendance_id) REFERENCES attendance_records(id),
    FOREIGN KEY (actor_id) REFERENCES users(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
