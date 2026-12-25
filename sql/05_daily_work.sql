-- =====================================================================================
--  Surya Fish Adda V9.0 - 05 DAILY WORK  (examples: run ONE statement at a time, not the whole file)
--  In MySQL Workbench put the cursor on a line and press Ctrl+Enter.
-- =====================================================================================
USE suryafishadda;

-- ---------- LOOK ----------
SELECT * FROM v_today_orders;
SELECT * FROM v_kitchen_queue;
SELECT * FROM v_delivery_queue;
SELECT * FROM v_daily_profit ORDER BY business_date DESC LIMIT 7;
SELECT * FROM v_menu_prices;
SELECT * FROM v_messages LIMIT 30;

-- ---------- CHANGE (remove the two dashes to use) ----------
-- UPDATE menu_item SET price = 130.00, cost = 65.00 WHERE code = 'FISH_FRY';
-- UPDATE menu_item SET available = b'0' WHERE code = 'CRAB_MASALA';                 -- sold out today
-- INSERT INTO expense (business_date, category, amount, note, created_by, created_at) VALUES (CURDATE(), 'Gas', 450.00, 'Cylinder', 'admin', NOW(6));
-- DELETE FROM welcome_line WHERE lang = 'en' AND line_no > 0;                       -- back to the built-in welcome words

-- Bookings are business records: cancel them on the Admin screen, never DELETE them.
-- Tokens and bookings are created only by the app (it locks daily_counter so no token repeats). Do not insert them by hand.
