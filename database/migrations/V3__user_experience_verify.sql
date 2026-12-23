USE devlogix;

-- 신규 필드와 형식
SELECT TABLE_NAME, COLUMN_NAME, COLUMN_TYPE, IS_NULLABLE, COLUMN_DEFAULT
FROM information_schema.COLUMNS
WHERE TABLE_SCHEMA = DATABASE()
  AND (
      (TABLE_NAME = 'users' AND COLUMN_NAME = 'token_version')
      OR (TABLE_NAME = 'error_records' AND COLUMN_NAME = 'other_memo')
      OR (TABLE_NAME = 'troubleshootings' AND COLUMN_NAME = 'other_memo')
  )
ORDER BY TABLE_NAME, ORDINAL_POSITION;

-- 이미지 테이블 컬럼 확인
SELECT COLUMN_NAME, COLUMN_TYPE, IS_NULLABLE, COLUMN_DEFAULT
FROM information_schema.COLUMNS
WHERE TABLE_SCHEMA = DATABASE()
  AND TABLE_NAME = 'image_attachments'
ORDER BY ORDINAL_POSITION;

-- 이미지 테이블 외래키와 체크 제약 확인
SELECT TABLE_NAME, CONSTRAINT_NAME, CONSTRAINT_TYPE
FROM information_schema.TABLE_CONSTRAINTS
WHERE CONSTRAINT_SCHEMA = DATABASE()
  AND TABLE_NAME = 'image_attachments'
ORDER BY CONSTRAINT_TYPE, CONSTRAINT_NAME;

SELECT CONSTRAINT_NAME, COLUMN_NAME, REFERENCED_TABLE_NAME, REFERENCED_COLUMN_NAME
FROM information_schema.KEY_COLUMN_USAGE
WHERE CONSTRAINT_SCHEMA = DATABASE()
  AND TABLE_NAME = 'image_attachments'
  AND REFERENCED_TABLE_NAME IS NOT NULL
ORDER BY CONSTRAINT_NAME, ORDINAL_POSITION;

-- 기존 핵심 데이터 행 수: 적용 전 기록한 백업/기준 값과 비교하세요.
SELECT 'users' AS table_name, COUNT(*) AS row_count FROM users
UNION ALL
SELECT 'error_records', COUNT(*) FROM error_records
UNION ALL
SELECT 'error_details', COUNT(*) FROM error_details
UNION ALL
SELECT 'ai_analyses', COUNT(*) FROM ai_analyses
UNION ALL
SELECT 'troubleshootings', COUNT(*) FROM troubleshootings;

-- 무결성 점검: 정상 적용 후 두 결과 모두 0이어야 합니다.
SELECT COUNT(*) AS invalid_token_versions
FROM users
WHERE token_version IS NULL OR token_version < 0;

SELECT COUNT(*) AS invalid_image_rows
FROM image_attachments
WHERE size_bytes <= 0
   OR size_bytes > 5242880
   OR NOT (
       (error_record_id IS NOT NULL AND troubleshooting_id IS NULL)
       OR (error_record_id IS NULL AND troubleshooting_id IS NOT NULL)
   );

SELECT COUNT(*) AS orphaned_image_rows
FROM image_attachments i
LEFT JOIN users u ON u.id = i.user_id
LEFT JOIN error_records e ON e.id = i.error_record_id
LEFT JOIN troubleshootings t ON t.id = i.troubleshooting_id
WHERE u.id IS NULL
   OR (i.error_record_id IS NOT NULL AND e.id IS NULL)
   OR (i.troubleshooting_id IS NOT NULL AND t.id IS NULL);
