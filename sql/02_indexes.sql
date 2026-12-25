-- =====================================================================================
--  Surya Fish Adda V9.0 - 02 INDEXES
--  MySQL has no CREATE INDEX IF NOT EXISTS, so each one is created only when it is missing.
--  Safe to run again. Plain statement of each index is in the comment above it.
-- =====================================================================================
USE suryafishadda;

-- today's order list
--   CREATE INDEX ix_booking_day ON booking (business_date);
SET @ddl = IF((SELECT COUNT(*) FROM information_schema.statistics WHERE table_schema = DATABASE() AND table_name = 'booking' AND index_name = 'ix_booking_day') = 0,
              'CREATE INDEX ix_booking_day ON booking (business_date)', 'DO 0');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

-- a customer's own orders
--   CREATE INDEX ix_booking_phone ON booking (phone);
SET @ddl = IF((SELECT COUNT(*) FROM information_schema.statistics WHERE table_schema = DATABASE() AND table_name = 'booking' AND index_name = 'ix_booking_phone') = 0,
              'CREATE INDEX ix_booking_phone ON booking (phone)', 'DO 0');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

-- follow an order without a login (one key = one booking)
--   CREATE UNIQUE INDEX ix_booking_key ON booking (customer_key);
SET @ddl = IF((SELECT COUNT(*) FROM information_schema.statistics WHERE table_schema = DATABASE() AND table_name = 'booking' AND index_name = 'ix_booking_key') = 0,
              'CREATE UNIQUE INDEX ix_booking_key ON booking (customer_key)', 'DO 0');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

-- kitchen and delivery queues
--   CREATE INDEX ix_booking_day_status ON booking (business_date, status);
SET @ddl = IF((SELECT COUNT(*) FROM information_schema.statistics WHERE table_schema = DATABASE() AND table_name = 'booking' AND index_name = 'ix_booking_day_status') = 0,
              'CREATE INDEX ix_booking_day_status ON booking (business_date, status)', 'DO 0');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

-- dishes of one booking (also serves the foreign key)
--   CREATE INDEX ix_item_booking ON booking_item (booked_at, token_no);
SET @ddl = IF((SELECT COUNT(*) FROM information_schema.statistics WHERE table_schema = DATABASE() AND table_name = 'booking_item' AND index_name = 'ix_item_booking') = 0,
              'CREATE INDEX ix_item_booking ON booking_item (booked_at, token_no)', 'DO 0');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

-- sales per dish
--   CREATE INDEX ix_item_menu ON booking_item (menu_code);
SET @ddl = IF((SELECT COUNT(*) FROM information_schema.statistics WHERE table_schema = DATABASE() AND table_name = 'booking_item' AND index_name = 'ix_item_menu') = 0,
              'CREATE INDEX ix_item_menu ON booking_item (menu_code)', 'DO 0');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

-- auto-cancel sweep every 5 seconds
--   CREATE INDEX ix_pending_state ON pending_order (state, deadline);
SET @ddl = IF((SELECT COUNT(*) FROM information_schema.statistics WHERE table_schema = DATABASE() AND table_name = 'pending_order' AND index_name = 'ix_pending_state') = 0,
              'CREATE INDEX ix_pending_state ON pending_order (state, deadline)', 'DO 0');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

-- day's expenses
--   CREATE INDEX ix_expense_day ON expense (business_date);
SET @ddl = IF((SELECT COUNT(*) FROM information_schema.statistics WHERE table_schema = DATABASE() AND table_name = 'expense' AND index_name = 'ix_expense_day') = 0,
              'CREATE INDEX ix_expense_day ON expense (business_date)', 'DO 0');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

-- messages due now
--   CREATE INDEX ix_outbox_due ON dispatch_outbox (status, next_attempt_at);
SET @ddl = IF((SELECT COUNT(*) FROM information_schema.statistics WHERE table_schema = DATABASE() AND table_name = 'dispatch_outbox' AND index_name = 'ix_outbox_due') = 0,
              'CREATE INDEX ix_outbox_due ON dispatch_outbox (status, next_attempt_at)', 'DO 0');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

-- Rs 1 tests waiting for the hotel
--   CREATE INDEX ix_retest_day_token ON booking_retest (business_date, token_no);
SET @ddl = IF((SELECT COUNT(*) FROM information_schema.statistics WHERE table_schema = DATABASE() AND table_name = 'booking_retest' AND index_name = 'ix_retest_day_token') = 0,
              'CREATE INDEX ix_retest_day_token ON booking_retest (business_date, token_no)', 'DO 0');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;
