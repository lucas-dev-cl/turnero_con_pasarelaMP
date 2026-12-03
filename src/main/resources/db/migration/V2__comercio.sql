-- Soporte multi-tenant: cada comercio es un inquilino independiente.
-- Requiere que V1__inicializacion.sql haya creado las tablas base.

CREATE TABLE comercio (
    id bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    nombre varchar(100) NOT NULL,
    dueno_email varchar(255) NOT NULL UNIQUE,
    activo boolean NOT NULL DEFAULT true
);

-- Comercio por defecto: pasa a ser el dueno de todos los datos existentes.
INSERT INTO comercio (nombre, dueno_email, activo)
VALUES ('Peluqueria Demo', 'admin@turnero.com', true);

-- app_user
ALTER TABLE app_user ADD COLUMN comercio_id bigint REFERENCES comercio (id);
UPDATE app_user SET comercio_id = 1 WHERE comercio_id IS NULL;
ALTER TABLE app_user ALTER COLUMN comercio_id SET NOT NULL;
CREATE INDEX ix_app_user_comercio ON app_user (comercio_id);

-- barber
ALTER TABLE barber ADD COLUMN comercio_id bigint REFERENCES comercio (id);
UPDATE barber SET comercio_id = 1 WHERE comercio_id IS NULL;
ALTER TABLE barber ALTER COLUMN comercio_id SET NOT NULL;
ALTER TABLE barber ADD CONSTRAINT barber_id_comercio_key UNIQUE (id, comercio_id);
CREATE INDEX ix_barber_comercio ON barber (comercio_id);

-- service
ALTER TABLE service ADD COLUMN comercio_id bigint REFERENCES comercio (id);
UPDATE service SET comercio_id = 1 WHERE comercio_id IS NULL;
ALTER TABLE service ALTER COLUMN comercio_id SET NOT NULL;
ALTER TABLE service ADD CONSTRAINT service_id_comercio_key UNIQUE (id, comercio_id);
CREATE INDEX ix_service_comercio ON service (comercio_id);

-- customer: el telefono deja de ser unico global y pasa a ser unico por comercio
ALTER TABLE customer ADD COLUMN comercio_id bigint REFERENCES comercio (id);
UPDATE customer SET comercio_id = 1 WHERE comercio_id IS NULL;
ALTER TABLE customer ALTER COLUMN comercio_id SET NOT NULL;
ALTER TABLE customer DROP CONSTRAINT customer_phone_key;
ALTER TABLE customer ADD CONSTRAINT customer_comercio_phone_key UNIQUE (comercio_id, phone);
ALTER TABLE customer ADD CONSTRAINT customer_id_comercio_key UNIQUE (id, comercio_id);

-- appointment
ALTER TABLE appointment ADD COLUMN comercio_id bigint REFERENCES comercio (id);
UPDATE appointment SET comercio_id = 1 WHERE comercio_id IS NULL;
ALTER TABLE appointment ALTER COLUMN comercio_id SET NOT NULL;
ALTER TABLE appointment ADD CONSTRAINT appointment_id_comercio_key UNIQUE (id, comercio_id);
CREATE INDEX ix_appointment_comercio_inicio ON appointment (comercio_id, starts_at);

-- time_off
ALTER TABLE time_off ADD COLUMN comercio_id bigint REFERENCES comercio (id);
UPDATE time_off SET comercio_id = 1 WHERE comercio_id IS NULL;
ALTER TABLE time_off ALTER COLUMN comercio_id SET NOT NULL;
CREATE INDEX ix_time_off_comercio ON time_off (comercio_id, ends_at);

-- business_settings: pasa de una fila global con id a una fila por comercio
ALTER TABLE business_settings ADD COLUMN comercio_id bigint REFERENCES comercio (id);
UPDATE business_settings SET comercio_id = 1 WHERE comercio_id IS NULL;
ALTER TABLE business_settings ALTER COLUMN comercio_id SET NOT NULL;
ALTER TABLE business_settings DROP CONSTRAINT business_settings_pkey;
ALTER TABLE business_settings DROP COLUMN id;
ALTER TABLE business_settings ADD PRIMARY KEY (comercio_id);

-- FKs compuestas: un turno no puede mezclar barbero/servicio/cliente de otro comercio
ALTER TABLE appointment ADD CONSTRAINT appointment_barber_comercio_fk
    FOREIGN KEY (barber_id, comercio_id) REFERENCES barber (id, comercio_id);
ALTER TABLE appointment ADD CONSTRAINT appointment_service_comercio_fk
    FOREIGN KEY (service_id, comercio_id) REFERENCES service (id, comercio_id);
ALTER TABLE appointment ADD CONSTRAINT appointment_customer_comercio_fk
    FOREIGN KEY (customer_id, comercio_id) REFERENCES customer (id, comercio_id);

-- Una ausencia solo puede apuntar a un barbero del mismo comercio
ALTER TABLE time_off ADD CONSTRAINT time_off_barber_comercio_fk
    FOREIGN KEY (barber_id, comercio_id) REFERENCES barber (id, comercio_id);
