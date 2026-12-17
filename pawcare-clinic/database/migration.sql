-- Non-destructive migration script for an existing pawcare_db created from the initial starter-kit.
CREATE DATABASE IF NOT EXISTS pawcare_db CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
USE pawcare_db;

DROP PROCEDURE IF EXISTS migrate_pawcare_schema;
DELIMITER //
CREATE PROCEDURE migrate_pawcare_schema()
BEGIN
  IF NOT EXISTS (
    SELECT 1 FROM INFORMATION_SCHEMA.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'stays' AND COLUMN_NAME = 'reschedule_count'
  ) THEN
    ALTER TABLE stays ADD COLUMN reschedule_count INT NOT NULL DEFAULT 0;
  END IF;

  IF NOT EXISTS (
    SELECT 1 FROM INFORMATION_SCHEMA.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'stays' AND COLUMN_NAME = 'total_fee'
  ) THEN
    ALTER TABLE stays ADD COLUMN total_fee INT NOT NULL DEFAULT 0;
  END IF;

  IF NOT EXISTS (
    SELECT 1 FROM INFORMATION_SCHEMA.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'stays' AND COLUMN_NAME = 'discount'
  ) THEN
    ALTER TABLE stays ADD COLUMN discount INT NOT NULL DEFAULT 0;
  END IF;

  IF NOT EXISTS (
    SELECT 1 FROM INFORMATION_SCHEMA.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'stays' AND COLUMN_NAME = 'final_amount'
  ) THEN
    ALTER TABLE stays ADD COLUMN final_amount INT NULL;
  END IF;
END //
DELIMITER ;

CALL migrate_pawcare_schema();
DROP PROCEDURE IF EXISTS migrate_pawcare_schema;

CREATE TABLE IF NOT EXISTS reschedule_logs (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  stay_id BIGINT NOT NULL,
  old_check_in_date DATE NOT NULL,
  new_check_in_date DATE NOT NULL,
  days_notice INT NOT NULL,
  fee INT NOT NULL,
  performed_date DATE NOT NULL,
  INDEX idx_reschedule_logs_stay_id (stay_id),
  CONSTRAINT fk_reschedule_logs_stay FOREIGN KEY (stay_id) REFERENCES stays(id)
);

UPDATE stays
SET final_amount = total_price + total_fee - discount
WHERE status = 'COMPLETED' AND final_amount IS NULL;
