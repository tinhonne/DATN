-- Apply to an existing GoalGuard database before deploying the updated backend.
ALTER TABLE courts ADD COLUMN deleted_at DATETIME DEFAULT NULL;
ALTER TABLE bookings ADD COLUMN status_before_court_cancellation VARCHAR(255) DEFAULT NULL;
