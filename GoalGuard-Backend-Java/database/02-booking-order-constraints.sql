-- Upgrade an existing GoalGuard database created from the previous dump.
-- Fresh databases already get these definitions from Database/goalguard.sql.

ALTER TABLE `orders`
  ADD KEY `ix_orders_court` (`court_id`),
  ADD CONSTRAINT `chk_orders_quantity` CHECK (`quantity` > 0),
  ADD CONSTRAINT `fk_orders_court` FOREIGN KEY (`court_id`) REFERENCES `courts` (`id`) ON DELETE SET NULL;

ALTER TABLE `bookings`
  ADD CONSTRAINT `chk_bookings_time` CHECK (`end_time` > `start_time`),
  ADD KEY `ix_bookings_court_date` (`court_id`, `booking_date`);

ALTER TABLE `bookings`
  DROP KEY `court_id`;
