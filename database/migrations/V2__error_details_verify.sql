USE devlogix;

-- Each existing error should have a legacy detail at sort_order 0.
SELECT e.id AS error_record_id
FROM error_records e
LEFT JOIN error_details d
    ON d.error_record_id = e.id
   AND d.sort_order = 0
WHERE d.id IS NULL;

-- A zero-row result means legacy message/code values match the backfill.
SELECT e.id AS error_record_id,
       e.error_message AS legacy_error_message,
       d.error_message AS detail_error_message,
       e.code_snippet AS legacy_code_snippet,
       d.code_snippet AS detail_code_snippet
FROM error_records e
JOIN error_details d
    ON d.error_record_id = e.id
   AND d.sort_order = 0
WHERE e.error_message <> d.error_message
   OR NOT (e.code_snippet <=> d.code_snippet);

-- These counts should be zero. The unique constraint also prevents duplicates.
SELECT COUNT(*) AS orphan_detail_count
FROM error_details d
LEFT JOIN error_records e ON e.id = d.error_record_id
WHERE e.id IS NULL;

SELECT error_record_id, sort_order, COUNT(*) AS duplicate_count
FROM error_details
GROUP BY error_record_id, sort_order
HAVING COUNT(*) > 1;

-- Compare total parents to their first migrated details.
SELECT
    (SELECT COUNT(*) FROM error_records) AS error_record_count,
    (SELECT COUNT(*) FROM error_details WHERE sort_order = 0) AS first_detail_count;
