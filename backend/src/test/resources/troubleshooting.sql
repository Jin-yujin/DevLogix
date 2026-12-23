CREATE TABLE IF NOT EXISTS error_records (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT NOT NULL,
    title VARCHAR(200) NOT NULL,
    language VARCHAR(50) NOT NULL,
    framework VARCHAR(100),
    error_message TEXT NOT NULL,
    code_snippet TEXT,
    other_memo TEXT,
    status VARCHAR(20) NOT NULL DEFAULT 'UNSOLVED',
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP
        ON UPDATE CURRENT_TIMESTAMP,
    deleted_at DATETIME,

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
    other_memo TEXT,
    is_favorite BOOLEAN NOT NULL DEFAULT FALSE,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP
        ON UPDATE CURRENT_TIMESTAMP,
    deleted_at DATETIME,

    CONSTRAINT fk_troubleshooting_error
        FOREIGN KEY (error_record_id)
        REFERENCES error_records(id)
        ON DELETE CASCADE
);

CREATE TABLE IF NOT EXISTS error_status_history (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    error_record_id BIGINT NOT NULL,
    status VARCHAR(20) NOT NULL,
    changed_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (error_record_id) REFERENCES error_records(id) ON DELETE CASCADE
);

CREATE TABLE IF NOT EXISTS troubleshooting_improvement_analyses (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    troubleshooting_id BIGINT NOT NULL,
    summary TEXT NOT NULL,
    stability TEXT NOT NULL,
    performance TEXT NOT NULL,
    maintainability TEXT NOT NULL,
    considerations TEXT NOT NULL,
    suggested_effect TEXT NOT NULL,
    model_name VARCHAR(100) NOT NULL,
    analyzed_at DATETIME NOT NULL,
    input_hash CHAR(64) NOT NULL,
    input_snapshot TEXT NOT NULL,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (troubleshooting_id) REFERENCES troubleshootings(id) ON DELETE CASCADE
);

CREATE TABLE IF NOT EXISTS weekly_growth_reports (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT NOT NULL,
    week_start DATE NOT NULL,
    week_end DATE NOT NULL,
    statistics_snapshot TEXT NOT NULL,
    report_content TEXT NOT NULL,
    evidence_snapshot TEXT NOT NULL,
    evidence_hash CHAR(64) NOT NULL,
    model_name VARCHAR(100),
    generated_at DATETIME NOT NULL,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP
        ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT uq_growth_report_user_week UNIQUE (user_id, week_start),
    FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE
);

CREATE TABLE IF NOT EXISTS image_attachments (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT NOT NULL,
    error_record_id BIGINT,
    troubleshooting_id BIGINT,
    file_name VARCHAR(255) NOT NULL,
    content_type VARCHAR(20) NOT NULL,
    size_bytes INT NOT NULL,
    sort_order INT NOT NULL DEFAULT 0,
    image_data BLOB NOT NULL,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT chk_image_attachment_target
        CHECK ((error_record_id IS NOT NULL AND troubleshooting_id IS NULL)
            OR (error_record_id IS NULL AND troubleshooting_id IS NOT NULL)),
    CONSTRAINT fk_image_attachment_user
        FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE,
    CONSTRAINT fk_image_attachment_error
        FOREIGN KEY (error_record_id) REFERENCES error_records(id) ON DELETE CASCADE,
    CONSTRAINT fk_image_attachment_troubleshooting
        FOREIGN KEY (troubleshooting_id) REFERENCES troubleshootings(id) ON DELETE CASCADE
);
