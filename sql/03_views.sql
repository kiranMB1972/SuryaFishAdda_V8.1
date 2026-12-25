-- =====================================================================================
--  Surya Fish Adda V9.0 - 03 VIEWS  (read-only reports; the app does not depend on them)
--  "Today" is always the date in India, also when the server clock is UTC (Aiven).
--  Try:  SELECT * FROM v_today_orders;
-- =====================================================================================
USE suryafishadda;

CREATE OR REPLACE VIEW v_today_orders AS
SELECT b.token_no, DATE_FORMAT(b.booked_at, '%d-%b-%Y %H:%i:%s') AS booked, b.mode, b.status, b.customer_name, b.phone,
       b.items_total, b.delivery_charge, b.grand_total, b.payment_method, IF(b.paid, 'YES', 'NO') AS paid
FROM booking b
WHERE b.business_date = DATE(UTC_TIMESTAMP() + INTERVAL 330 MINUTE)
ORDER BY b.token_no;

CREATE OR REPLACE VIEW v_booking_details AS
SELECT b.business_date, b.token_no, b.booked_at, b.mode, b.status, i.menu_code, i.name_en, i.qty, i.unit_price, i.line_total,
       b.grand_total, IF(b.paid, 'YES', 'NO') AS paid
FROM booking b JOIN booking_item i ON i.booked_at = b.booked_at AND i.token_no = b.token_no;

CREATE OR REPLACE VIEW v_kitchen_queue AS
SELECT b.token_no, b.mode, b.status, GROUP_CONCAT(CONCAT(i.qty, ' x ', i.name_en) ORDER BY i.id SEPARATOR ', ') AS dishes
FROM booking b JOIN booking_item i ON i.booked_at = b.booked_at AND i.token_no = b.token_no
WHERE b.business_date = DATE(UTC_TIMESTAMP() + INTERVAL 330 MINUTE) AND b.status IN ('CONFIRMED', 'PREPARING')
GROUP BY b.booked_at, b.token_no, b.mode, b.status
ORDER BY b.token_no;

CREATE OR REPLACE VIEW v_delivery_queue AS
SELECT b.token_no, b.status, b.customer_name, b.phone, b.address_text, b.landmark, ROUND(b.distance_metres / 1000, 1) AS km, b.maps_link,
       b.grand_total, IF(b.paid, 'YES', 'NO') AS paid
FROM booking b
WHERE b.business_date = DATE(UTC_TIMESTAMP() + INTERVAL 330 MINUTE) AND b.mode = 'ONLINE'
  AND b.status IN ('CONFIRMED', 'PREPARING', 'READY', 'OUT_FOR_DELIVERY')
ORDER BY b.token_no;

CREATE OR REPLACE VIEW v_unpaid_orders AS
SELECT b.business_date, b.token_no, b.status, b.customer_name, b.phone, b.grand_total, IF(b.payment_claimed, 'YES', 'NO') AS customer_says_paid, b.upi_ref
FROM booking b WHERE b.paid = b'0' AND b.status <> 'CANCELLED';

CREATE OR REPLACE VIEW v_dish_sales AS
SELECT b.business_date, i.menu_code, MAX(i.name_en) AS dish, SUM(i.qty) AS plates, SUM(i.line_total) AS sales, SUM(i.qty * COALESCE(i.unit_cost, 0)) AS cost
FROM booking b JOIN booking_item i ON i.booked_at = b.booked_at AND i.token_no = b.token_no
WHERE b.status <> 'CANCELLED'
GROUP BY b.business_date, i.menu_code;

CREATE OR REPLACE VIEW v_daily_sales AS
SELECT b.business_date, COUNT(*) AS bookings, SUM(b.mode = 'AT_HOTEL') AS at_hotel, SUM(b.mode = 'ONLINE') AS online,
       SUM(COALESCE(b.items_total, 0)) AS item_sales, SUM(COALESCE(b.delivery_charge, 0)) AS delivery_charges,
       SUM(COALESCE(b.items_total, 0) + COALESCE(b.delivery_charge, 0)) AS total_sales,
       SUM(IF(b.paid, 0, COALESCE(b.grand_total, 0))) AS unpaid
FROM booking b WHERE b.status <> 'CANCELLED' GROUP BY b.business_date;

CREATE OR REPLACE VIEW v_daily_expenses AS
SELECT business_date, SUM(amount) AS expenses FROM expense GROUP BY business_date;

-- Same rule as the app's end-of-day report: sales + delivery - cost of the plates - expenses
CREATE OR REPLACE VIEW v_daily_profit AS
SELECT d.business_date, COALESCE(s.total_sales, 0) AS total_sales, COALESCE(c.cost, 0) AS cost_of_food, COALESCE(e.expenses, 0) AS expenses,
       COALESCE(s.total_sales, 0) - COALESCE(c.cost, 0) - COALESCE(e.expenses, 0) AS net_profit
FROM (SELECT business_date FROM booking UNION SELECT business_date FROM expense) d
LEFT JOIN v_daily_sales s ON s.business_date = d.business_date
LEFT JOIN (SELECT business_date, SUM(cost) AS cost FROM v_dish_sales GROUP BY business_date) c ON c.business_date = d.business_date
LEFT JOIN v_daily_expenses e ON e.business_date = d.business_date;

CREATE OR REPLACE VIEW v_menu_prices AS
SELECT sort_order, code, SUBSTRING_INDEX(name_en, '|', 1) AS dish_en, SUBSTRING_INDEX(name_kn, '|', 1) AS dish_kn, price, cost, price - cost AS margin, IF(available, 'YES', 'NO') AS available
FROM menu_item ORDER BY sort_order;

CREATE OR REPLACE VIEW v_messages AS
SELECT created_at, grp, kind, target, status, channel, attempts, last_error, sent_at FROM dispatch_outbox ORDER BY created_at DESC;
