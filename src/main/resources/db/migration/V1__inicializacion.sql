-- Turnero: esquema base (previo al soporte multi-tenant).
-- V2 agrega comercio_id y las claves compuestas por comercio.

-- Usuarios del panel de administracion
CREATE TABLE app_user (
    id bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    email varchar(255) NOT NULL UNIQUE,
    password_hash varchar(255) NOT NULL
);

-- Barberos/empleados
CREATE TABLE barber (
    id bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    name varchar(255) NOT NULL,
    active boolean NOT NULL DEFAULT true,
    commission_pct numeric(5,2) NOT NULL DEFAULT 50.00
);

-- Servicios ofrecidos
CREATE TABLE service (
    id bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    name varchar(255) NOT NULL,
    duration_min integer NOT NULL,
    price numeric(10,2) NOT NULL,
    active boolean NOT NULL DEFAULT true
);

-- Clientes. Antes del multi-tenant el telefono era unico a nivel global;
-- V2 reemplaza esta restriccion por una por comercio.
CREATE TABLE customer (
    id bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    name varchar(255) NOT NULL,
    phone varchar(255) NOT NULL,
    CONSTRAINT customer_phone_key UNIQUE (phone)
);

-- Configuracion del negocio. V2 la convierte en una fila por comercio.
CREATE TABLE business_settings (
    id bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    slot_interval_min integer NOT NULL DEFAULT 15,
    min_notice_min integer NOT NULL DEFAULT 60,
    max_days_ahead integer NOT NULL DEFAULT 30,
    cancel_notice_min integer NOT NULL DEFAULT 120
);

-- Turnos.
-- COMPLETED = pendiente (reservado, todavia no atendido).
-- CONFIRMED = atendido y cobrado (dispara la comision del barbero).
CREATE TABLE appointment (
    id bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    barber_id bigint NOT NULL REFERENCES barber (id),
    service_id bigint NOT NULL REFERENCES service (id),
    customer_id bigint NOT NULL REFERENCES customer (id),
    starts_at timestamptz NOT NULL,
    ends_at timestamptz NOT NULL,
    status varchar(255) NOT NULL DEFAULT 'COMPLETED'
        CHECK (status IN ('CONFIRMED', 'CANCELLED', 'COMPLETED', 'NO_SHOW')),
    source varchar(255) NOT NULL DEFAULT 'WEB'
        CHECK (source IN ('WEB', 'ADMIN', 'WHATSAPP')),
    price numeric(10,2) NOT NULL,
    discount_amount numeric(10,2) NOT NULL DEFAULT 0,
    discount_reason varchar(255),
    commission_pct numeric(5,2),
    manage_token uuid NOT NULL UNIQUE,
    created_at timestamptz NOT NULL DEFAULT now()
);

CREATE INDEX ix_appointment_barber_starts ON appointment (barber_id, starts_at);
CREATE INDEX ix_appointment_customer_starts ON appointment (customer_id, starts_at);
CREATE INDEX ix_appointment_status ON appointment (status);

-- Ausencias de un barbero o feriados del comercio (barber_id nulo)
CREATE TABLE time_off (
    id bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    barber_id bigint REFERENCES barber (id),
    starts_at timestamptz NOT NULL,
    ends_at timestamptz NOT NULL,
    reason varchar(255)
);

CREATE INDEX ix_time_off_barber_starts ON time_off (barber_id, starts_at);

-- Horarios semanales de cada barbero
CREATE TABLE working_hours (
    id bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    barber_id bigint NOT NULL REFERENCES barber (id) ON DELETE CASCADE,
    weekday integer NOT NULL CHECK (weekday BETWEEN 1 AND 7),
    start_time time NOT NULL,
    end_time time NOT NULL,
    CHECK (end_time > start_time)
);

CREATE INDEX ix_working_hours_barber ON working_hours (barber_id);

-- Servicios que puede realizar cada barbero
CREATE TABLE barber_service (
    barber_id bigint NOT NULL REFERENCES barber (id) ON DELETE CASCADE,
    service_id bigint NOT NULL REFERENCES service (id) ON DELETE CASCADE,
    active boolean NOT NULL DEFAULT true,
    PRIMARY KEY (barber_id, service_id)
);

CREATE INDEX ix_barber_service_service ON barber_service (service_id);
