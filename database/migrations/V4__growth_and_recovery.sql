-- DevLogix V4: 휴지통, 보관 기간, 해결 이력, 주간 성장 리포트
-- MySQL 8.4 / V3 적용 DB 대상. 실제 데이터는 삭제하거나 초기화하지 않습니다.
USE devlogix;

SET @v4_has_column = (
    SELECT COUNT(*) FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE()
      AND TABLE_NAME = 'error_records'
      AND COLUMN_NAME = 'deleted_at'
);
SET @v4_ddl = IF(@v4_has_column = 0,
    'ALTER TABLE error_records ADD COLUMN deleted_at DATETIME NULL',
    'SELECT 1');
PREPARE v4_stmt FROM @v4_ddl;
EXECUTE v4_stmt;
DEALLOCATE PREPARE v4_stmt;

SET @v4_has_column = (
    SELECT COUNT(*) FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE()
      AND TABLE_NAME = 'troubleshootings'
      AND COLUMN_NAME = 'deleted_at'
);
SET @v4_ddl = IF(@v4_has_column = 0,
    'ALTER TABLE troubleshootings ADD COLUMN deleted_at DATETIME NULL',
    'SELECT 1');
PREPARE v4_stmt FROM @v4_ddl;
EXECUTE v4_stmt;
DEALLOCATE PREPARE v4_stmt;

SET @v4_has_index = (
    SELECT COUNT(*) FROM information_schema.STATISTICS
    WHERE TABLE_SCHEMA = DATABASE()
      AND TABLE_NAME = 'error_records'
      AND INDEX_NAME = 'idx_error_deleted_at'
);
SET @v4_ddl = IF(@v4_has_index = 0,
    'CREATE INDEX idx_error_deleted_at ON error_records (deleted_at)',
    'SELECT 1');
PREPARE v4_stmt FROM @v4_ddl;
EXECUTE v4_stmt;
DEALLOCATE PREPARE v4_stmt;

SET @v4_has_index = (
    SELECT COUNT(*) FROM information_schema.STATISTICS
    WHERE TABLE_SCHEMA = DATABASE()
      AND TABLE_NAME = 'error_records'
      AND INDEX_NAME = 'idx_error_user_deleted_created'
);
SET @v4_ddl = IF(@v4_has_index = 0,
    'CREATE INDEX idx_error_user_deleted_created ON error_records (user_id, deleted_at, created_at)',
    'SELECT 1');
PREPARE v4_stmt FROM @v4_ddl;
EXECUTE v4_stmt;
DEALLOCATE PREPARE v4_stmt;

SET @v4_has_index = (
    SELECT COUNT(*) FROM information_schema.STATISTICS
    WHERE TABLE_SCHEMA = DATABASE()
      AND TABLE_NAME = 'troubleshootings'
      AND INDEX_NAME = 'idx_troubleshooting_deleted_created'
);
SET @v4_ddl = IF(@v4_has_index = 0,
    'CREATE INDEX idx_troubleshooting_deleted_created ON troubleshootings (deleted_at, created_at)',
    'SELECT 1');
PREPARE v4_stmt FROM @v4_ddl;
EXECUTE v4_stmt;
DEALLOCATE PREPARE v4_stmt;

SET @v4_has_index = (
    SELECT COUNT(*) FROM information_schema.STATISTICS
    WHERE TABLE_SCHEMA = DATABASE()
      AND TABLE_NAME = 'troubleshootings'
      AND INDEX_NAME = 'idx_troubleshooting_parent_deleted'
);
SET @v4_ddl = IF(@v4_has_index = 0,
    'CREATE INDEX idx_troubleshooting_parent_deleted ON troubleshootings (error_record_id, deleted_at)',
    'SELECT 1');
PREPARE v4_stmt FROM @v4_ddl;
EXECUTE v4_stmt;
DEALLOCATE PREPARE v4_stmt;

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

-- V4 이전 기록에는 정확한 상태 전이 시각이 없어 가짜 이력을 채우지 않습니다.
