-- DevLogix V3: 프로필, 비밀번호 토큰 무효화, 메모, 이미지 첨부
-- Target: MySQL 8.4. information_schema 검사로 컬럼 추가를 재실행할 수 있게 합니다.
-- 부분 적용 또는 기존 테이블의 구조가 다르면 먼저 V3__user_experience_verify.sql로 확인하세요.
USE devlogix;

SET @v3_has_column = (
    SELECT COUNT(*) FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'users' AND COLUMN_NAME = 'token_version'
);
SET @v3_ddl = IF(@v3_has_column = 0,
    'ALTER TABLE users ADD COLUMN token_version BIGINT NOT NULL DEFAULT 0',
    'SELECT 1');
PREPARE v3_stmt FROM @v3_ddl;
EXECUTE v3_stmt;
DEALLOCATE PREPARE v3_stmt;

SET @v3_has_column = (
    SELECT COUNT(*) FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'error_records' AND COLUMN_NAME = 'other_memo'
);
SET @v3_ddl = IF(@v3_has_column = 0,
    'ALTER TABLE error_records ADD COLUMN other_memo TEXT NULL',
    'SELECT 1');
PREPARE v3_stmt FROM @v3_ddl;
EXECUTE v3_stmt;
DEALLOCATE PREPARE v3_stmt;

SET @v3_has_column = (
    SELECT COUNT(*) FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'troubleshootings' AND COLUMN_NAME = 'other_memo'
);
SET @v3_ddl = IF(@v3_has_column = 0,
    'ALTER TABLE troubleshootings ADD COLUMN other_memo TEXT NULL',
    'SELECT 1');
PREPARE v3_stmt FROM @v3_ddl;
EXECUTE v3_stmt;
DEALLOCATE PREPARE v3_stmt;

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
