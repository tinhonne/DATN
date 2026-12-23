-- MySQL 8 / DBeaver: select the target schema and run the entire script (Alt+X).
SET NAMES utf8mb4;
DROP PROCEDURE IF EXISTS gg_migrate_03_court_history;
DELIMITER $$
CREATE PROCEDURE gg_migrate_03_court_history()
SQL SECURITY INVOKER
BEGIN
    IF NOT EXISTS (
        SELECT 1 FROM information_schema.columns
        WHERE table_schema = DATABASE() AND table_name = 'courts' AND column_name = 'deleted_at'
    ) THEN
        ALTER TABLE `courts` ADD COLUMN `deleted_at` DATETIME;
    END IF;
    IF NOT EXISTS (
        SELECT 1 FROM information_schema.columns
        WHERE table_schema = DATABASE() AND table_name = 'bookings' AND column_name = 'status_before_court_cancellation'
    ) THEN
        ALTER TABLE `bookings` ADD COLUMN `status_before_court_cancellation` VARCHAR(255);
    END IF;
END$$
DELIMITER ;
CALL gg_migrate_03_court_history();
DROP PROCEDURE gg_migrate_03_court_history;
