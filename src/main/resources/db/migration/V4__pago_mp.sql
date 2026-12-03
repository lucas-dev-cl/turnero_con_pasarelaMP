-- Pagos online de un turno
CREATE TABLE pago (
    id bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    turno_id bigint NOT NULL,
    monto numeric(12,2) NOT NULL CHECK (monto > 0),
    estado varchar(20) NOT NULL CHECK (estado IN ('PENDIENTE', 'APROBADO', 'RECHAZADO', 'CANCELADO', 'REEMBOLSADO')),
    idempotency_key uuid NOT NULL UNIQUE,
    mp_order_id varchar(64) UNIQUE,
    checkout_url varchar(500),
    creado_en timestamptz NOT NULL,
    actualizado_en timestamptz NOT NULL,
    comercio_id bigint NOT NULL REFERENCES comercio (id)
);

CREATE INDEX ix_pago_turno ON pago (turno_id);
CREATE UNIQUE INDEX ux_pago_turno_pendiente ON pago (turno_id) WHERE estado = 'PENDIENTE';
CREATE UNIQUE INDEX ux_pago_turno_aprobado ON pago (turno_id) WHERE estado = 'APROBADO';
CREATE INDEX ix_pago_comercio ON pago (comercio_id, creado_en);

-- FK compuesta: el pago y el turno deben pertenecer al mismo comercio
ALTER TABLE pago ADD CONSTRAINT pago_turno_comercio_fk
    FOREIGN KEY (turno_id, comercio_id) REFERENCES appointment (id, comercio_id);

-- Cuenta de Mercado Pago de cada comercio (tokens cifrados)
CREATE TABLE comercio_mercado_pago (
    comercio_id bigint PRIMARY KEY REFERENCES comercio (id),
    mp_user_id bigint NOT NULL,
    access_token text NOT NULL,
    refresh_token text NOT NULL,
    vence_en timestamptz NOT NULL,
    actualizado_en timestamptz NOT NULL
);

-- Estados temporales del flujo OAuth
CREATE TABLE mp_oauth_state (
    state varchar(64) PRIMARY KEY,
    comercio_id bigint NOT NULL REFERENCES comercio (id),
    vence_en timestamptz NOT NULL
);

CREATE INDEX ix_mp_oauth_state_comercio ON mp_oauth_state (comercio_id);
