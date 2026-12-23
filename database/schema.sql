CREATE DATABASE IF NOT EXISTS devlogix
    DEFAULT CHARACTER SET utf8mb4
    COLLATE utf8mb4_0900_ai_ci;

USE devlogix;

-- 1. 회원 정보
CREATE TABLE IF NOT EXISTS users (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    email VARCHAR(100) NOT NULL UNIQUE,
    password VARCHAR(255) NOT NULL,
    nickname VARCHAR(50) NOT NULL,
    token_version BIGINT NOT NULL DEFAULT 0,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP
        ON UPDATE CURRENT_TIMESTAMP
);

-- 2. 에러 기록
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
    deleted_at DATETIME NULL,

    KEY idx_error_user_deleted_created (user_id, deleted_at, created_at),
    KEY idx_error_deleted_at (deleted_at),

    CONSTRAINT fk_error_user
        FOREIGN KEY (user_id)
        REFERENCES users(id)
        ON DELETE CASCADE,

    CONSTRAINT chk_error_status
        CHECK (status IN ('UNSOLVED', 'SOLVED'))
);

-- 3. 에러별 파일/메시지/코드 상세 (신규 설치용)
CREATE TABLE IF NOT EXISTS error_details (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    error_record_id BIGINT NOT NULL,
    file_path VARCHAR(500),
    error_message TEXT NOT NULL,
    code_snippet TEXT,
    sort_order INT UNSIGNED NOT NULL DEFAULT 0,

    CONSTRAINT uq_error_details_order
        UNIQUE (error_record_id, sort_order),
    CONSTRAINT fk_error_details_record
        FOREIGN KEY (error_record_id)
        REFERENCES error_records(id)
        ON DELETE CASCADE
);

-- 4. AI 분석 결과
CREATE TABLE IF NOT EXISTS ai_analyses (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    error_record_id BIGINT NOT NULL,
    root_cause TEXT NOT NULL,
    explanation TEXT NOT NULL,
    solution TEXT NOT NULL,
    suggested_code TEXT,
    model_name VARCHAR(100),
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT fk_analysis_error
        FOREIGN KEY (error_record_id)
        REFERENCES error_records(id)
        ON DELETE CASCADE
);

-- 5. 트러블슈팅 기록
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
    deleted_at DATETIME NULL,

    KEY idx_troubleshooting_deleted_created (deleted_at, created_at),
    KEY idx_troubleshooting_parent_deleted (error_record_id, deleted_at),

    CONSTRAINT fk_troubleshooting_error
        FOREIGN KEY (error_record_id)
        REFERENCES error_records(id)
        ON DELETE CASCADE
);

-- 6. 에러 및 트러블슈팅 이미지 (DB 백업·트랜잭션과 함께 관리)
CREATE TABLE IF NOT EXISTS image_attachments (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT NOT NULL,
    error_record_id BIGINT,
    troubleshooting_id BIGINT,
    file_name VARCHAR(255) NOT NULL,
    content_type VARCHAR(100) NOT NULL,
    size_bytes BIGINT NOT NULL,
    sort_order INT UNSIGNED NOT NULL DEFAULT 0,
    image_data LONGBLOB NOT NULL,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT uq_image_error_order
        UNIQUE (error_record_id, sort_order),
    CONSTRAINT uq_image_troubleshooting_order
        UNIQUE (troubleshooting_id, sort_order),
    CONSTRAINT fk_image_user
        FOREIGN KEY (user_id)
        REFERENCES users(id)
        ON DELETE CASCADE,
    CONSTRAINT fk_image_error
        FOREIGN KEY (error_record_id)
        REFERENCES error_records(id)
        ON DELETE CASCADE,
    CONSTRAINT fk_image_troubleshooting
        FOREIGN KEY (troubleshooting_id)
        REFERENCES troubleshootings(id)
        ON DELETE CASCADE,
    CONSTRAINT chk_image_attachment_target
        CHECK (
            (error_record_id IS NOT NULL AND troubleshooting_id IS NULL)
            OR (error_record_id IS NULL AND troubleshooting_id IS NOT NULL)
        ),
    CONSTRAINT chk_image_attachment_size
        CHECK (size_bytes > 0 AND size_bytes <= 5242880)
);

-- 7. 에러 해결 상태 전이 이력. V4 적용 이전의 정확한 해결 시각은 복원할 수 없습니다.
CREATE TABLE IF NOT EXISTS error_status_history (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    error_record_id BIGINT NOT NULL,
    status VARCHAR(20) NOT NULL,
    changed_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,

    KEY idx_error_status_week (status, changed_at, error_record_id),
    CONSTRAINT fk_error_status_history_record
        FOREIGN KEY (error_record_id)
        REFERENCES error_records(id)
        ON DELETE CASCADE,
    CONSTRAINT chk_error_status_history_status
        CHECK (status IN ('SOLVED', 'UNSOLVED'))
);

-- 8. 저장된 트러블슈팅 AI 개선 효과 분석 스냅샷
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
    input_snapshot LONGTEXT NOT NULL,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,

    KEY idx_improvement_analysis_latest (troubleshooting_id, analyzed_at, id),
    CONSTRAINT fk_improvement_analysis_troubleshooting
        FOREIGN KEY (troubleshooting_id)
        REFERENCES troubleshootings(id)
        ON DELETE CASCADE
);

-- 9. 주간 AI 성장 리포트와 생성 당시 근거 스냅샷
CREATE TABLE IF NOT EXISTS weekly_growth_reports (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT NOT NULL,
    week_start DATE NOT NULL,
    week_end DATE NOT NULL,
    statistics_snapshot LONGTEXT NOT NULL,
    report_content LONGTEXT NOT NULL,
    evidence_snapshot LONGTEXT NOT NULL,
    evidence_hash CHAR(64) NOT NULL,
    model_name VARCHAR(100),
    generated_at DATETIME NOT NULL,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP
        ON UPDATE CURRENT_TIMESTAMP,

    CONSTRAINT uq_growth_report_user_week UNIQUE (user_id, week_start),
    KEY idx_growth_report_user_week (user_id, week_start),
    CONSTRAINT fk_growth_report_user
        FOREIGN KEY (user_id)
        REFERENCES users(id)
        ON DELETE CASCADE,
    CONSTRAINT chk_growth_report_week CHECK (week_end >= week_start)
);
