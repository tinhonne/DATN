SET @has_notification_role = (
    SELECT COUNT(*)
    FROM information_schema.columns
    WHERE table_schema = DATABASE() AND table_name = 'notifications' AND column_name = 'role'
);
SET @notification_role_sql = IF(
    @has_notification_role = 0,
    'ALTER TABLE notifications ADD COLUMN role VARCHAR(255) NULL',
    'SELECT 1'
);
PREPARE notification_role_statement FROM @notification_role_sql;
EXECUTE notification_role_statement;
DEALLOCATE PREPARE notification_role_statement;
