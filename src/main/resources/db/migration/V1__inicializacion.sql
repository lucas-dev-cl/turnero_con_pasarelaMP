CREATE EXTENSION IF NOT EXISTS btree_gist;
CREATE TABLE barber (id bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY, name text NOT NULL, active boolean NOT NULL DEFAULT true);
CREATE TABLE service (id bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY, name text NOT NULL, duration_min int NOT NULL CHECK (duration_min > 0), price numeric(10,2) NOT NULL, active boolean NOT NULL DEFAULT true);
CREATE TABLE barber_service (barber_id bigint REFERENCES barber, service_id bigint REFERENCES service, active boolean NOT NULL DEFAULT true, PRIMARY KEY (barber_id, service_id));
CREATE TABLE working_hours (id bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY, barber_id bigint NOT NULL REFERENCES barber, weekday int NOT NULL CHECK (weekday BETWEEN 1 AND 7), start_time time NOT NULL, end_time time NOT NULL, CHECK (end_time > start_time), UNIQUE (barber_id, weekday, start_time));
CREATE TABLE time_off (id bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY, barber_id bigint REFERENCES barber, starts_at timestamptz NOT NULL, ends_at timestamptz NOT NULL, reason text, CHECK (ends_at > starts_at));
CREATE TABLE customer (id bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY, name text NOT NULL, phone text NOT NULL UNIQUE);
CREATE TABLE appointment (
  id bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
  barber_id bigint NOT NULL, service_id bigint NOT NULL, customer_id bigint NOT NULL REFERENCES customer,
  starts_at timestamptz NOT NULL, ends_at timestamptz NOT NULL,
  status text NOT NULL DEFAULT 'CONFIRMED' CHECK (status IN ('CONFIRMED','CANCELLED','COMPLETED','NO_SHOW')),
  source text NOT NULL DEFAULT 'WEB' CHECK (source IN ('WEB','ADMIN','WHATSAPP')),
  price numeric(10,2) NOT NULL,
  manage_token uuid NOT NULL UNIQUE DEFAULT gen_random_uuid(),
  created_at timestamptz NOT NULL DEFAULT now(),
  CHECK (ends_at > starts_at),
  FOREIGN KEY (barber_id, service_id) REFERENCES barber_service,
  EXCLUDE USING gist (barber_id WITH =, tstzrange(starts_at, ends_at) WITH &&) WHERE (status <> 'CANCELLED')
);
CREATE TABLE app_user (id bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY, email text NOT NULL UNIQUE, password_hash text NOT NULL);
CREATE TABLE business_settings (id int PRIMARY KEY DEFAULT 1 CHECK (id = 1), slot_interval_min int NOT NULL DEFAULT 15, min_notice_min int NOT NULL DEFAULT 30, max_days_ahead int NOT NULL DEFAULT 30, cancel_notice_min int NOT NULL DEFAULT 120);
INSERT INTO business_settings (id) VALUES (1);

-- Indices (PK, UNIQUE y EXCLUDE ya crean los suyos)
CREATE INDEX appointment_starts_at_idx ON appointment (starts_at);       -- agenda semanal del admin
CREATE INDEX appointment_customer_idx ON appointment (customer_id, starts_at); -- historial del cliente
CREATE INDEX barber_service_service_idx ON barber_service (service_id);  -- quienes hacen un servicio
CREATE INDEX time_off_ends_at_idx ON time_off (ends_at);                 -- ausencias vigentes