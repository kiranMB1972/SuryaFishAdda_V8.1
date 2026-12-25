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
