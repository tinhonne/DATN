-- MySQL 8 / DBeaver: select the target schema and run the entire script (Alt+X).
SET NAMES utf8mb4;
DROP PROCEDURE IF EXISTS gg_migrate_05_notification_custom_type;
DELIMITER $$
CREATE PROCEDURE gg_migrate_05_notification_custom_type()
SQL SECURITY INVOKER
BEGIN
    IF NOT EXISTS (
        SELECT 1 FROM information_schema.columns
        WHERE table_schema = DATABASE() AND table_name = 'notifications' AND column_name = 'custom_type_name'
    ) THEN
        ALTER TABLE notifications ADD COLUMN custom_type_name VARCHAR(100) DEFAULT NULL;
    END IF;
END$$
DELIMITER ;
CALL gg_migrate_05_notification_custom_type();
DROP PROCEDURE gg_migrate_05_notification_custom_type;
