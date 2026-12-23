USE devlogix;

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

INSERT INTO error_details
    (error_record_id, file_path, error_message, code_snippet, sort_order)
SELECT e.id, NULL, e.error_message, e.code_snippet, 0
FROM error_records e
WHERE NOT EXISTS (
    SELECT 1
    FROM error_details d
    WHERE d.error_record_id = e.id
      AND d.sort_order = 0
);
