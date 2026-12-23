USE devlogix;

-- 삭제 컬럼은 DATETIME NULL 2개입니다. 신규 테이블의 컬럼과 형식도 확인합니다.
SELECT TABLE_NAME, COLUMN_NAME, COLUMN_TYPE, IS_NULLABLE
FROM information_schema.COLUMNS
WHERE TABLE_SCHEMA = DATABASE()
  AND ((TABLE_NAME = 'error_records' AND COLUMN_NAME = 'deleted_at')
    OR (TABLE_NAME = 'troubleshootings' AND COLUMN_NAME = 'deleted_at')
    OR TABLE_NAME IN ('error_status_history', 'troubleshooting_improvement_analyses', 'weekly_growth_reports'))
ORDER BY TABLE_NAME, ORDINAL_POSITION;

-- 신규 테이블과 인덱스
SELECT TABLE_NAME, TABLE_ROWS
FROM information_schema.TABLES
WHERE TABLE_SCHEMA = DATABASE()
  AND TABLE_NAME IN (
      'error_status_history',
      'troubleshooting_improvement_analyses',
      'weekly_growth_reports'
  )
ORDER BY TABLE_NAME;

SELECT TABLE_NAME, INDEX_NAME, NON_UNIQUE, GROUP_CONCAT(COLUMN_NAME ORDER BY SEQ_IN_INDEX) AS columns_in_index
FROM information_schema.STATISTICS
WHERE TABLE_SCHEMA = DATABASE()
  AND (
      (TABLE_NAME = 'error_records' AND INDEX_NAME IN ('idx_error_user_deleted_created', 'idx_error_deleted_at'))
      OR (TABLE_NAME = 'troubleshootings' AND INDEX_NAME IN (
          'idx_troubleshooting_deleted_created', 'idx_troubleshooting_parent_deleted'
      ))
      OR (TABLE_NAME = 'error_status_history' AND INDEX_NAME = 'idx_error_status_week')
      OR (TABLE_NAME = 'troubleshooting_improvement_analyses'
          AND INDEX_NAME = 'idx_improvement_analysis_latest')
      OR (TABLE_NAME = 'weekly_growth_reports' AND INDEX_NAME IN (
          'uq_growth_report_user_week', 'idx_growth_report_user_week'
      ))
  )
GROUP BY TABLE_NAME, INDEX_NAME, NON_UNIQUE
ORDER BY TABLE_NAME, INDEX_NAME;

-- FK / UNIQUE / CHECK 선언 확인
SELECT TABLE_NAME, CONSTRAINT_NAME, CONSTRAINT_TYPE
FROM information_schema.TABLE_CONSTRAINTS
WHERE CONSTRAINT_SCHEMA = DATABASE()
  AND TABLE_NAME IN (
      'error_status_history',
      'troubleshooting_improvement_analyses',
      'weekly_growth_reports'
  )
ORDER BY TABLE_NAME, CONSTRAINT_TYPE, CONSTRAINT_NAME;

-- 신규 외래 키 3개의 부모 테이블과 CASCADE 삭제 규칙을 확인합니다.
SELECT k.TABLE_NAME, k.COLUMN_NAME, k.REFERENCED_TABLE_NAME, k.REFERENCED_COLUMN_NAME, r.DELETE_RULE
FROM information_schema.KEY_COLUMN_USAGE k
JOIN information_schema.REFERENTIAL_CONSTRAINTS r
  ON r.CONSTRAINT_SCHEMA = k.CONSTRAINT_SCHEMA AND r.TABLE_NAME = k.TABLE_NAME
  AND r.CONSTRAINT_NAME = k.CONSTRAINT_NAME
WHERE k.CONSTRAINT_SCHEMA = DATABASE()
  AND k.TABLE_NAME IN ('error_status_history', 'troubleshooting_improvement_analyses', 'weekly_growth_reports')
ORDER BY k.TABLE_NAME;

-- 신규 이력 수는 기존 행과 별개이며, V4 적용 직후에는 0이어도 정상입니다.
SELECT 'error_status_history' AS table_name, COUNT(*) AS row_count FROM error_status_history
UNION ALL
SELECT 'troubleshooting_improvement_analyses', COUNT(*) FROM troubleshooting_improvement_analyses
UNION ALL
SELECT 'weekly_growth_reports', COUNT(*) FROM weekly_growth_reports;

-- 아래 무결성 오류 건수는 모두 0이어야 합니다.
SELECT 'error_deleted_before_creation' AS check_name, COUNT(*) AS invalid_rows
FROM error_records WHERE deleted_at < created_at
UNION ALL
SELECT 'troubleshooting_deleted_before_creation', COUNT(*)
FROM troubleshootings WHERE deleted_at < created_at
UNION ALL
SELECT 'orphan_status_history', COUNT(*)
FROM error_status_history h LEFT JOIN error_records e ON e.id = h.error_record_id WHERE e.id IS NULL
UNION ALL
SELECT 'orphan_improvement_analysis', COUNT(*)
FROM troubleshooting_improvement_analyses a LEFT JOIN troubleshootings t ON t.id = a.troubleshooting_id
WHERE t.id IS NULL
UNION ALL
SELECT 'orphan_weekly_report', COUNT(*)
FROM weekly_growth_reports r LEFT JOIN users u ON u.id = r.user_id WHERE u.id IS NULL
UNION ALL
SELECT 'orphan_error_detail', COUNT(*)
FROM error_details d LEFT JOIN error_records e ON e.id = d.error_record_id WHERE e.id IS NULL
UNION ALL
SELECT 'orphan_ai_analysis', COUNT(*)
FROM ai_analyses a LEFT JOIN error_records e ON e.id = a.error_record_id WHERE e.id IS NULL
UNION ALL
SELECT 'orphan_troubleshooting', COUNT(*)
FROM troubleshootings t LEFT JOIN error_records e ON e.id = t.error_record_id WHERE e.id IS NULL
UNION ALL
SELECT 'orphan_image', COUNT(*)
FROM image_attachments i LEFT JOIN users u ON u.id = i.user_id
LEFT JOIN error_records e ON e.id = i.error_record_id
LEFT JOIN troubleshootings t ON t.id = i.troubleshooting_id
WHERE u.id IS NULL OR (i.error_record_id IS NOT NULL AND e.id IS NULL)
   OR (i.troubleshooting_id IS NOT NULL AND t.id IS NULL)
UNION ALL
SELECT 'duplicate_user_week', COUNT(*)
FROM (
    SELECT user_id, week_start FROM weekly_growth_reports GROUP BY user_id, week_start HAVING COUNT(*) > 1
) duplicate_weeks
UNION ALL
SELECT 'invalid_report_week', COUNT(*)
FROM weekly_growth_reports WHERE WEEKDAY(week_start) <> 0 OR DATEDIFF(week_end, week_start) <> 6
UNION ALL
SELECT 'invalid_status_history', COUNT(*)
FROM error_status_history WHERE status NOT IN ('SOLVED', 'UNSOLVED');

-- V4 적용 전 같은 세션에서 @v4_before_counts를 기록하면 증감이 0인지 확인할 수 있습니다.
-- 세션 기준값이 없다면 before_count가 NULL이므로 백업/외부 기준값과 직접 비교합니다.
WITH counts AS (
    SELECT 'users' AS table_name, COUNT(*) AS row_count FROM users
    UNION ALL SELECT 'error_records', COUNT(*) FROM error_records
    UNION ALL SELECT 'error_details', COUNT(*) FROM error_details
    UNION ALL SELECT 'ai_analyses', COUNT(*) FROM ai_analyses
    UNION ALL SELECT 'troubleshootings', COUNT(*) FROM troubleshootings
    UNION ALL SELECT 'image_attachments', COUNT(*) FROM image_attachments
), comparison AS (
    SELECT table_name, row_count,
           CAST(JSON_UNQUOTE(JSON_EXTRACT(@v4_before_counts, CONCAT('$.', table_name))) AS SIGNED) AS before_count
    FROM counts
)
SELECT table_name, before_count, row_count AS after_count, CAST(row_count AS SIGNED) - before_count AS delta
FROM comparison;
