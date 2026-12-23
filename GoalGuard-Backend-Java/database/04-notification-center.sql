-- MySQL 8 / DBeaver: select the target schema and run the entire script (Alt+X).
SET NAMES utf8mb4;
DROP PROCEDURE IF EXISTS gg_migrate_04_notification_center;
DELIMITER $$
CREATE PROCEDURE gg_migrate_04_notification_center()
SQL SECURITY INVOKER
BEGIN
    IF NOT EXISTS (
        SELECT 1 FROM information_schema.columns
        WHERE table_schema = DATABASE() AND table_name = 'notifications' AND column_name = 'role'
    ) THEN
        ALTER TABLE `notifications` ADD COLUMN `role` VARCHAR(255);
    END IF;
    IF NOT EXISTS (
        SELECT 1 FROM information_schema.columns
        WHERE table_schema = DATABASE() AND table_name = 'notifications' AND column_name = 'type'
    ) THEN
        ALTER TABLE `notifications` ADD COLUMN `type` VARCHAR(50) NOT NULL DEFAULT 'SYSTEM';
    END IF;
    IF NOT EXISTS (
        SELECT 1 FROM information_schema.columns
        WHERE table_schema = DATABASE() AND table_name = 'notifications' AND column_name = 'summary'
    ) THEN
        ALTER TABLE `notifications` ADD COLUMN `summary` VARCHAR(255);
    END IF;
    IF NOT EXISTS (
        SELECT 1 FROM information_schema.columns
        WHERE table_schema = DATABASE() AND table_name = 'notifications' AND column_name = 'reference_type'
    ) THEN
        ALTER TABLE `notifications` ADD COLUMN `reference_type` VARCHAR(32);
    END IF;
    IF NOT EXISTS (
        SELECT 1 FROM information_schema.columns
        WHERE table_schema = DATABASE() AND table_name = 'notifications' AND column_name = 'reference_id'
    ) THEN
        ALTER TABLE `notifications` ADD COLUMN `reference_id` BIGINT;
    END IF;
    IF NOT EXISTS (
        SELECT 1 FROM information_schema.columns
        WHERE table_schema = DATABASE() AND table_name = 'notifications' AND column_name = 'created_by'
    ) THEN
        ALTER TABLE `notifications` ADD COLUMN `created_by` INT;
    END IF;
    IF NOT EXISTS (
        SELECT 1 FROM information_schema.columns
        WHERE table_schema = DATABASE() AND table_name = 'notifications' AND column_name = 'event_key'
    ) THEN
        ALTER TABLE `notifications` ADD COLUMN `event_key` VARCHAR(120) UNIQUE;
    END IF;
END$$
DELIMITER ;
CALL gg_migrate_04_notification_center();
DROP PROCEDURE gg_migrate_04_notification_center;

CREATE TABLE IF NOT EXISTS notification_recipients (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    notification_id INT NOT NULL,
    user_id INT NOT NULL,
    read_at DATETIME(6),
    created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    UNIQUE KEY uk_notification_user (notification_id,user_id),
    KEY ix_inbox (user_id,created_at,id),
    KEY ix_unread (user_id,read_at),
    FOREIGN KEY (notification_id) REFERENCES notifications(id) ON DELETE CASCADE,
    FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE
) ENGINE=InnoDB;

-- Only recover notices where the original recipient is known.
START TRANSACTION;
INSERT INTO notifications (title,content,type,reference_type,reference_id,event_key,created_at)
SELECT CONCAT('Lịch #',b.id,' đã bị hủy'),
       CONCAT('Sân ',c.name,' đã ngừng hoạt động. ',b.booking_date,' ',b.start_time,' - ',b.end_time,
              IF(b.status_before_court_cancellation='final','. Lịch đã thanh toán. Vui lòng liên hệ để được hỗ trợ.','')),
       'BOOKING_CANCELLED','BOOKING',b.id,CONCAT('COURT_CANCEL:',b.id),c.deleted_at
FROM bookings b JOIN courts c ON c.id=b.court_id
WHERE b.status='cancelled_by_court' AND c.deleted_at IS NOT NULL
AND NOT EXISTS (SELECT 1 FROM notifications n WHERE n.event_key=CONCAT('COURT_CANCEL:',b.id));
INSERT INTO notification_recipients (notification_id,user_id,created_at)
SELECT n.id,b.user_id,n.created_at FROM notifications n JOIN bookings b ON n.event_key=CONCAT('COURT_CANCEL:',b.id)
JOIN users u ON u.id=b.user_id
WHERE NOT EXISTS (SELECT 1 FROM notification_recipients r WHERE r.notification_id=n.id);
COMMIT;
