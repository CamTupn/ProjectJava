-- Run manually against the intended database after backup and review.
-- Preserve IDs, foreign keys, and alert lifecycle status.
-- Do not reload seed.sql on an existing database.
START TRANSACTION;
UPDATE alerts
SET alert_type = 'MACHINE_OFFLINE', updated_at = updated_at
WHERE alert_type = 'MACHINE_CONNECTION' AND id > 0;
UPDATE alerts
SET alert_type = 'DEVICE_ERROR', updated_at = updated_at
WHERE alert_type = 'HARDWARE_ERROR' AND id > 0;
COMMIT;
