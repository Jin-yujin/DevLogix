CREATE TABLE IF NOT EXISTS error_records (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT NOT NULL,
    title VARCHAR(200) NOT NULL,
    language VARCHAR(50) NOT NULL,
    framework VARCHAR(100),
    error_message TEXT NOT NULL,
    code_snippet TEXT,
    status VARCHAR(20) NOT NULL DEFAULT 'UNSOLVED',
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP
        ON UPDATE CURRENT_TIMESTAMP,

    CONSTRAINT fk_error_user
        FOREIGN KEY (user_id)
        REFERENCES users(id)
        ON DELETE CASCADE,

    CONSTRAINT chk_error_status
        CHECK (status IN ('UNSOLVED', 'SOLVED'))
);

CREATE TABLE IF NOT EXISTS error_details (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    error_record_id BIGINT NOT NULL,
    file_path VARCHAR(500),
    error_message TEXT NOT NULL,
    code_snippet TEXT,
    sort_order INT NOT NULL DEFAULT 0,
    CONSTRAINT uq_error_details_order UNIQUE (error_record_id, sort_order),
    CONSTRAINT fk_error_details_record
        FOREIGN KEY (error_record_id)
        REFERENCES error_records(id)
        ON DELETE CASCADE
);

CREATE TABLE IF NOT EXISTS troubleshootings (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    error_record_id BIGINT NOT NULL,
    title VARCHAR(200) NOT NULL,
    resolution_note TEXT,
    original_code TEXT,
    improved_code TEXT,
    improvement_reason TEXT NOT NULL,
    improvement_effect TEXT,
    is_favorite BOOLEAN NOT NULL DEFAULT FALSE,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP
        ON UPDATE CURRENT_TIMESTAMP,

    CONSTRAINT fk_troubleshooting_error
        FOREIGN KEY (error_record_id)
        REFERENCES error_records(id)
        ON DELETE CASCADE
);
