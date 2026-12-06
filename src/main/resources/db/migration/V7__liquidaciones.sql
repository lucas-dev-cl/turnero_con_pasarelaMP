-- Liquidaciones: una fila por cada vez que el dueno le paga a un barbero.
--
-- Ojo con los estados de este dominio: COMPLETED es el turno pendiente
-- (reservado, sin atender) y CONFIRMED el atendido/cobrado, que es el que
-- genera comision. Por eso "pendiente de liquidar" es CONFIRMED sin payout_id.

CREATE TABLE barber_payout (
    id                 bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    comercio_id        bigint        NOT NULL REFERENCES comercio (id),
    barber_id          bigint        NOT NULL,
    period_from        date          NOT NULL,
    period_to          date          NOT NULL,
    appointments_count int           NOT NULL CHECK (appointments_count > 0),
    total_amount       numeric(12,2) NOT NULL CHECK (total_amount >= 0),
    method             varchar(20)   NOT NULL CHECK (method IN ('CASH', 'TRANSFER', 'OTHER')),
    notes              varchar(300),
    paid_at            timestamptz   NOT NULL DEFAULT now(),
    CONSTRAINT barber_payout_periodo_valido CHECK (period_to >= period_from),
    CONSTRAINT barber_payout_id_comercio_key UNIQUE (id, comercio_id),
    -- Un barbero de otro comercio no puede entrar en la liquidacion
    CONSTRAINT barber_payout_barber_comercio_fk
        FOREIGN KEY (barber_id, comercio_id) REFERENCES barber (id, comercio_id)
);

CREATE INDEX ix_barber_payout_comercio_barber
    ON barber_payout (comercio_id, barber_id, paid_at DESC);

-- Sin tabla hija: cada turno apunta a la liquidacion que lo pago.
-- NULL = todavia pendiente de liquidar.
ALTER TABLE appointment ADD COLUMN payout_id bigint;

-- FK compuesta: la liquidacion y el turno tienen que ser del mismo comercio
ALTER TABLE appointment ADD CONSTRAINT appointment_payout_comercio_fk
    FOREIGN KEY (payout_id, comercio_id) REFERENCES barber_payout (id, comercio_id);

CREATE INDEX ix_appointment_payout ON appointment (payout_id);
