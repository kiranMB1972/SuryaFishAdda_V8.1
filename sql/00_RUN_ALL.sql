-- =====================================================================================
--  Surya Fish Adda V9.0 - 00 RUN ALL: database + tables + indexes + views + first menu
--  MySQL Workbench: File > Open SQL Script > this file > press the lightning button (Execute all).
--  Then right-click SCHEMAS > Refresh All. Safe to run again. Same statements as files 01 to 04.
-- =====================================================================================

-- =====================================================================================
--  Surya Fish Adda V9.0 - 01 TABLES                      (MySQL 8.0, schema: suryafishadda)
--  Safe to run again: existing tables and their data are never touched.
--  Built from the V9.0 Java entities; the app creates the same tables itself on first start.
-- =====================================================================================
CREATE DATABASE IF NOT EXISTS suryafishadda CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci;
USE suryafishadda;

-- Hotel admin / owner logins (password only as a BCrypt hash)
CREATE TABLE IF NOT EXISTS app_user (
  username       VARCHAR(40)  NOT NULL,
  password_hash  VARCHAR(100) NOT NULL,
  role           VARCHAR(20)  NOT NULL,
  display_name   VARCHAR(80),
  phone          VARCHAR(16),
  active         BIT(1)       NOT NULL DEFAULT b'1',
  PRIMARY KEY (username)
) ENGINE=InnoDB;

-- Fish menu. Names: "shown name|other spoken name|..." per language
CREATE TABLE IF NOT EXISTS menu_item (
  code        VARCHAR(40)   NOT NULL,
  sort_order  INT           NOT NULL DEFAULT 0,
  price       DECIMAL(10,2) NOT NULL,
  cost        DECIMAL(10,2) NOT NULL,
  available   BIT(1)        NOT NULL DEFAULT b'1',
  name_kn VARCHAR(600), name_ta VARCHAR(600), name_te VARCHAR(600), name_ml VARCHAR(600),
  name_hi VARCHAR(600), name_ur VARCHAR(600), name_ar VARCHAR(600), name_fa VARCHAR(600),
  name_en VARCHAR(600), name_es VARCHAR(600), name_fr VARCHAR(600),
  PRIMARY KEY (code)
) ENGINE=InnoDB;

-- Last token given out per day (row-locked by the app, so a token never repeats)
CREATE TABLE IF NOT EXISTS daily_counter (
  business_date  DATE NOT NULL,
  last_token     INT  NOT NULL DEFAULT 0,
  PRIMARY KEY (business_date)
) ENGINE=InnoDB;

-- Confirmed bookings. Primary key = token number + date-time stamp
CREATE TABLE IF NOT EXISTS booking (
  token_no             INT          NOT NULL,
  booked_at            DATETIME(6)  NOT NULL,
  business_date        DATE         NOT NULL,
  mode                 VARCHAR(20)  NOT NULL,                 -- AT_HOTEL | ONLINE
  status               VARCHAR(20)  NOT NULL,                 -- CONFIRMED PREPARING READY OUT_FOR_DELIVERY DELIVERED SERVED CANCELLED
  payment_method       VARCHAR(20),                           -- CASH UPI CASH_ON_DELIVERY RAZORPAY
  paid                 BIT(1)       NOT NULL DEFAULT b'0',
  payment_claimed      BIT(1)       NOT NULL DEFAULT b'0',
  upi_ref              VARCHAR(40),
  upi_payee            VARCHAR(40),
  customer_key         VARCHAR(36),
  razorpay_order_id    VARCHAR(40),
  razorpay_payment_id  VARCHAR(40),
  phone                VARCHAR(16),
  customer_name        VARCHAR(80),
  lang                 VARCHAR(5),
  address_text         VARCHAR(500),
  landmark             VARCHAR(200),
  lat DOUBLE, lng DOUBLE, distance_metres DOUBLE,
  maps_link            VARCHAR(200),
  items_total          DECIMAL(10,2),
  delivery_charge      DECIMAL(10,2),
  grand_total          DECIMAL(10,2),
  created_by           VARCHAR(40),
  updated_at           DATETIME(6),
  PRIMARY KEY (booked_at, token_no),
  CONSTRAINT uk_booking_day_token UNIQUE (business_date, token_no)   -- no second token N on the same day
) ENGINE=InnoDB;

-- Dishes of a booking (price and cost copied at booking time)
CREATE TABLE IF NOT EXISTS booking_item (
  id          BIGINT       NOT NULL AUTO_INCREMENT,
  token_no    INT          NOT NULL,
  booked_at   DATETIME(6)  NOT NULL,
  menu_code   VARCHAR(40)  NOT NULL,
  name_en     VARCHAR(120),
  qty         INT          NOT NULL,
  unit_price  DECIMAL(10,2),
  unit_cost   DECIMAL(10,2),
  line_total  DECIMAL(10,2),
  PRIMARY KEY (id),
  CONSTRAINT fk_item_booking FOREIGN KEY (booked_at, token_no) REFERENCES booking (booked_at, token_no)
) ENGINE=InnoDB;

-- Online orders waiting for the address confirmation (no token yet)
CREATE TABLE IF NOT EXISTS pending_order (
  id               VARCHAR(36)  NOT NULL,
  phone            VARCHAR(16)  NOT NULL,
  lang             VARCHAR(5),
  items_json       LONGTEXT     NOT NULL,
  lat DOUBLE, lng DOUBLE, accuracy_metres DOUBLE, distance_metres DOUBLE,
  address_text     VARCHAR(500),
  landmark         VARCHAR(200),
  customer_name    VARCHAR(80),
  created_at       DATETIME(6),
  deadline         DATETIME(6),
  state            VARCHAR(30)  NOT NULL,                     -- AWAITING_ADDRESS CONFIRMED CANCELLED_NO_RESPONSE CANCELLED_BY_CUSTOMER
  token_no         INT,
  business_date    DATE,
  PRIMARY KEY (id)
) ENGINE=InnoDB;

-- Day's running expenses (for the profit / loss report)
CREATE TABLE IF NOT EXISTS expense (
  id             BIGINT        NOT NULL AUTO_INCREMENT,
  business_date  DATE          NOT NULL,
  category       VARCHAR(40)   NOT NULL,
  amount         DECIMAL(10,2) NOT NULL,
  note           VARCHAR(200),
  created_by     VARCHAR(40),
  created_at     DATETIME(6),
  PRIMARY KEY (id)
) ENGINE=InnoDB;

-- The admin's own welcome words per language (no rows = built-in welcome)
CREATE TABLE IF NOT EXISTS welcome_line (
  id          BIGINT       NOT NULL AUTO_INCREMENT,
  lang        VARCHAR(5)   NOT NULL,
  line_no     INT          NOT NULL,
  text        VARCHAR(300) NOT NULL,
  updated_by  VARCHAR(40),
  updated_at  DATETIME(6),
  PRIMARY KEY (id),
  CONSTRAINT uk_welcome_lang_line UNIQUE (lang, line_no)
) ENGINE=InnoDB;

-- Admin settings (share text, radio links, pronunciation ...)
CREATE TABLE IF NOT EXISTS app_setting (
  setting_key    VARCHAR(60)   NOT NULL,
  setting_value  VARCHAR(1000),
  updated_by     VARCHAR(40),
  updated_at     DATETIME(6),
  PRIMARY KEY (setting_key)
) ENGINE=InnoDB;

-- SMS / WhatsApp / e-mail waiting to leave (Camel + RabbitMQ read this; a restart loses nothing)
CREATE TABLE IF NOT EXISTS dispatch_outbox (
  id               VARCHAR(36)   NOT NULL,
  dedupe_key       VARCHAR(80)   NOT NULL,
  grp              VARCHAR(8)    NOT NULL,                    -- PHONE | EMAIL
  kind             VARCHAR(40),
  target           VARCHAR(120),
  subject          VARCHAR(160),
  body             VARCHAR(1000) NOT NULL,
  status           VARCHAR(10)   NOT NULL,                    -- QUEUED RETRY SENT FAILED
  channel          VARCHAR(30),
  attempts         INT           NOT NULL DEFAULT 0,
  next_attempt_at  DATETIME(6)   NOT NULL,
  last_error       VARCHAR(300),
  created_at       DATETIME(6)   NOT NULL,
  sent_at          DATETIME(6),
  PRIMARY KEY (id),
  CONSTRAINT ux_outbox_key UNIQUE (dedupe_key)
) ENGINE=InnoDB;

-- Rs 1 UPI test per booking
CREATE TABLE IF NOT EXISTS booking_retest (
  customer_key   VARCHAR(36) NOT NULL,
  business_date  DATE        NOT NULL,
  token_no       INT         NOT NULL,
  state          VARCHAR(12) NOT NULL,                        -- NONE CLAIMED CONFIRMED
  upi_ref        VARCHAR(40),
  claimed_at     DATETIME(6),
  confirmed_at   DATETIME(6),
  PRIMARY KEY (customer_key)
) ENGINE=InnoDB;

-- V9.0: optional e-mail address a customer gave for one booking
CREATE TABLE IF NOT EXISTS booking_contact (
  customer_key  VARCHAR(36)  NOT NULL,
  email         VARCHAR(120),
  updated_at    DATETIME(6),
  PRIMARY KEY (customer_key)
) ENGINE=InnoDB;

-- V9.0: who wrote to the hotel's WhatsApp number, and when (Meta's 24-hour reply window)
CREATE TABLE IF NOT EXISTS whatsapp_contact (
  phone       VARCHAR(16) NOT NULL,                           -- digits, e.g. 919xxxxxxxxx
  last_in_at  DATETIME(6) NOT NULL,
  opted_out   BIT(1)      NOT NULL DEFAULT b'0',
  PRIMARY KEY (phone)
) ENGINE=InnoDB;

-- V9.0: WhatsApp messages sent per month (the app stops before the free monthly quota is used up)
CREATE TABLE IF NOT EXISTS whatsapp_usage (
  month_key   VARCHAR(7) NOT NULL,                            -- yyyy-MM
  sent_count  INT        NOT NULL DEFAULT 0,
  PRIMARY KEY (month_key)
) ENGINE=InnoDB;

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

-- =====================================================================================
--  Surya Fish Adda V9.0 - 04 FIRST MENU  (the same 10 dishes the app adds to an empty database)
--  INSERT IGNORE: a dish that is already there keeps the owner's own price and names.
--  Prices and costs are starting values - set the real ones on the Admin screen.
--  The admin login is NOT here: the app creates it on first start with an encrypted password.
-- =====================================================================================
USE suryafishadda;
SET NAMES utf8mb4;

INSERT IGNORE INTO menu_item (code, sort_order, price, cost, available,
  name_kn, name_ta, name_te, name_ml, name_hi, name_ur, name_ar, name_fa, name_en, name_es, name_fr)
VALUES ('FISH_FRY', 1, 120.00, 60.00, b'1',
  'ಮೀನು ಫ್ರೈ|ಮೀನಿನ ಫ್ರೈ|ಫಿಶ್ ಫ್ರೈ',
  'மீன் வறுவல்|மீன் ஃப்ரை|ஃபிஷ் ஃப்ரை|மீன் பொரியல்',
  'చేప వేపుడు|చేపల వేపుడు|చేపల ఫ్రై|ఫిష్ ఫ్రై',
  'മീൻ വറുത്തത്|മീൻ ഫ്രൈ|ഫിഷ് ഫ്രൈ|മീൻ പൊരിച്ചത്',
  'मछली फ्राई|फिश फ्राई|तली हुई मछली',
  'مچھلی فرائی|فش فرائی|تلی ہوئی مچھلی',
  'سمك مقلي|فش فراي',
  'ماهی سرخ کرده|ماهی سرخ‌شده|فیش فرای',
  'Fish Fry|fish fried',
  'Pescado frito|pescado frita',
  'Poisson frit|poissons frits');

INSERT IGNORE INTO menu_item (code, sort_order, price, cost, available,
  name_kn, name_ta, name_te, name_ml, name_hi, name_ur, name_ar, name_fa, name_en, name_es, name_fr)
VALUES ('FISH_CURRY', 2, 140.00, 70.00, b'1',
  'ಮೀನು ಸಾರು|ಮೀನಿನ ಸಾರು|ಮೀನು ಕರಿ|ಫಿಶ್ ಕರಿ',
  'மீன் குழம்பு|மீன் கறி|ஃபிஷ் கறி',
  'చేపల పులుసు|చేప కూర|చేపల కూర|ఫిష్ కర్రీ',
  'മീൻ കറി|ഫിഷ് കറി',
  'मछली करी|फिश करी|मछली का सालन',
  'مچھلی کا سالن|مچھلی کری|فش کری',
  'كاري السمك|مرق السمك|فش كاري',
  'خورش ماهی|کاری ماهی|فیش کاری',
  'Fish Curry',
  'Curry de pescado',
  'Curry de poisson');

INSERT IGNORE INTO menu_item (code, sort_order, price, cost, available,
  name_kn, name_ta, name_te, name_ml, name_hi, name_ur, name_ar, name_fa, name_en, name_es, name_fr)
VALUES ('FISH_BIRYANI', 3, 180.00, 90.00, b'1',
  'ಮೀನು ಬಿರಿಯಾನಿ|ಫಿಶ್ ಬಿರಿಯಾನಿ',
  'மீன் பிரியாணி|ஃபிஷ் பிரியாணி',
  'చేప బిర్యానీ|చేపల బిర్యానీ|ఫిష్ బిర్యానీ',
  'മീൻ ബിരിയാണി|ഫിഷ് ബിരിയാണി',
  'फिश बिरयानी|मछली बिरयानी',
  'مچھلی بریانی|فش بریانی',
  'برياني السمك|برياني سمك',
  'بریانی ماهی|فیش بریانی',
  'Fish Biryani|fish biriyani',
  'Biryani de pescado|biriyani de pescado',
  'Biryani de poisson');

INSERT IGNORE INTO menu_item (code, sort_order, price, cost, available,
  name_kn, name_ta, name_te, name_ml, name_hi, name_ur, name_ar, name_fa, name_en, name_es, name_fr)
VALUES ('FISH_MEALS', 4, 150.00, 75.00, b'1',
  'ಮೀನು ಊಟ|ಫಿಶ್ ಮೀಲ್ಸ್',
  'மீன் சாப்பாடு|ஃபிஷ் மீல்ஸ்',
  'చేపల భోజనం|ఫిష్ మీల్స్',
  'മീൻ ഊണ്|മീൻ ഊൺ|ഫിഷ് മീൽസ്',
  'फिश मील्स|मछली थाली|फिश थाली',
  'مچھلی تھالی|فش میلز',
  'وجبة السمك|ثالي السمك',
  'غذای ماهی|سینی ماهی',
  'Fish Meals|fish meal|fish thali',
  'Menú de pescado|thali de pescado|comida de pescado',
  'Repas de poisson|thali de poisson');

INSERT IGNORE INTO menu_item (code, sort_order, price, cost, available,
  name_kn, name_ta, name_te, name_ml, name_hi, name_ur, name_ar, name_fa, name_en, name_es, name_fr)
VALUES ('PRAWN_FRY', 5, 200.00, 110.00, b'1',
  'ಸೀಗಡಿ ಫ್ರೈ|ಪ್ರಾನ್ ಫ್ರೈ',
  'இறால் வறுவல்|இறால் ஃப்ரை|பிரான் ஃப்ரை',
  'రొయ్యల వేపుడు|రొయ్యల ఫ్రై|ప్రాన్ ఫ్రై',
  'ചെമ്മീൻ വറുത്തത്|ചെമ്മീൻ ഫ്രൈ|പ്രോൺ ഫ്രൈ',
  'झींगा फ्राई|प्रॉन फ्राई|प्रोन फ्राई',
  'جھینگا فرائی|پران فرائی',
  'روبيان مقلي|جمبري مقلي',
  'میگو سرخ کرده|میگو سوخاری',
  'Prawn Fry|prawns fry|prawn fried',
  'Gambas fritas|camarones fritos|gamba frita',
  'Crevettes frites|crevette frite');

INSERT IGNORE INTO menu_item (code, sort_order, price, cost, available,
  name_kn, name_ta, name_te, name_ml, name_hi, name_ur, name_ar, name_fa, name_en, name_es, name_fr)
VALUES ('PRAWN_CURRY', 6, 220.00, 120.00, b'1',
  'ಸೀಗಡಿ ಸಾರು|ಸೀಗಡಿ ಕರಿ|ಪ್ರಾನ್ ಕರಿ',
  'இறால் குழம்பு|இறால் கறி|பிரான் கறி',
  'రొయ్యల కూర|రొయ్యల పులుసు|ప్రాన్ కర్రీ',
  'ചെമ്മീൻ കറി|പ്രോൺ കറി',
  'झींगा करी|प्रॉन करी',
  'جھینگا سالن|جھینگا کری|پران کری',
  'كاري الروبيان|كاري الجمبري',
  'خورش میگو|کاری میگو',
  'Prawn Curry|prawns curry',
  'Curry de gambas|curry de camarones',
  'Curry de crevettes');

INSERT IGNORE INTO menu_item (code, sort_order, price, cost, available,
  name_kn, name_ta, name_te, name_ml, name_hi, name_ur, name_ar, name_fa, name_en, name_es, name_fr)
VALUES ('CRAB_MASALA', 7, 250.00, 140.00, b'1',
  'ಏಡಿ ಮಸಾಲ|ಕ್ರ್ಯಾಬ್ ಮಸಾಲ|ಏಡಿ',
  'நண்டு மசாலா|நண்டு',
  'పీత మసాలా|పీతల కూర|క్రాబ్ మసాలా|పీత',
  'ഞണ്ട് മസാല|ഞണ്ട് കറി|ഞണ്ട്',
  'केकड़ा मसाला|क्रैब मसाला|केकड़ा',
  'کیکڑا مصالحہ|کریب مسالہ|کیکڑا',
  'سلطعون بالبهارات|كابوريا ماسالا|سلطعون|كابوريا',
  'خرچنگ ماسالا|خرچنگ',
  'Crab Masala|crab',
  'Cangrejo masala|cangrejo',
  'Crabe masala|crabe');

INSERT IGNORE INTO menu_item (code, sort_order, price, cost, available,
  name_kn, name_ta, name_te, name_ml, name_hi, name_ur, name_ar, name_fa, name_en, name_es, name_fr)
VALUES ('FISH_65', 8, 160.00, 80.00, b'1',
  'ಫಿಶ್ 65|ಮೀನು 65',
  'ஃபிஷ் 65|மீன் 65',
  'ఫిష్ 65|చేప 65',
  'ഫിഷ് 65|മീൻ 65',
  'फिश 65|फिश सिक्सटी फाइव',
  'فش 65|مچھلی 65',
  'سمك 65|فش 65',
  'ماهی 65|فیش 65',
  'Fish 65|fish sixty five',
  'Pescado 65',
  'Poisson 65');

INSERT IGNORE INTO menu_item (code, sort_order, price, cost, available,
  name_kn, name_ta, name_te, name_ml, name_hi, name_ur, name_ar, name_fa, name_en, name_es, name_fr)
VALUES ('SEER_TAWA_FRY', 9, 260.00, 150.00, b'1',
  'ಅಂಜಲ್ ತವಾ ಫ್ರೈ|ಅಂಜಲ್ ಫ್ರೈ|ಅಂಜಲ್',
  'வஞ்சிரம் தவா ஃப்ரை|வஞ்சிரம் வறுவல்|வஞ்சிரம்',
  'వంజరం తవా ఫ్రై|వంజరం వేపుడు|వంజరం',
  'നെയ്മീൻ തവ ഫ്രൈ|നെയ്മീൻ വറുത്തത്|നെയ്മീൻ',
  'सुरमई तवा फ्राई|सुरमई फ्राई|सीर फिश तवा फ्राई',
  'سرمئی توا فرائی|سرمئی',
  'سمك الكنعد المقلي|كنعد',
  'ماهی شیر سرخ کرده|ماهی شیر|شیر ماهی',
  'Seer Fish Tawa Fry|seer fish|anjal|surmai|tawa fry',
  'Carite a la plancha|carite',
  'Thazard à la plancha|thazard');

INSERT IGNORE INTO menu_item (code, sort_order, price, cost, available,
  name_kn, name_ta, name_te, name_ml, name_hi, name_ur, name_ar, name_fa, name_en, name_es, name_fr)
VALUES ('MACKEREL_FRY', 10, 110.00, 55.00, b'1',
  'ಬಂಗುಡೆ ಫ್ರೈ|ಬಂಗುಡೆ',
  'அயிலை மீன் வறுவல்|கானாங்கெளுத்தி வறுவல்|அயிலை|கானாங்கெளுத்தி',
  'కనగర్తల వేపుడు|కనగర్త',
  'അയല വറുത്തത്|അയല ഫ്രൈ|അയല',
  'बांगड़ा फ्राई|बांगड़ा|मैकरल फ्राई',
  'بانگڑا فرائی|بانگڑا',
  'سمك الماكريل المقلي|ماكريل',
  'ماکرل سرخ کرده|ماکرل',
  'Mackerel Fry|bangude|bangda|mackerel',
  'Caballa frita|caballa',
  'Maquereau frit|maquereau');

-- Check: 14 tables, 11 views, 10 dishes
SELECT (SELECT COUNT(*) FROM information_schema.tables WHERE table_schema = 'suryafishadda' AND table_type = 'BASE TABLE') AS tables_made,
       (SELECT COUNT(*) FROM information_schema.views WHERE table_schema = 'suryafishadda') AS views_made, (SELECT COUNT(*) FROM menu_item) AS dishes;
