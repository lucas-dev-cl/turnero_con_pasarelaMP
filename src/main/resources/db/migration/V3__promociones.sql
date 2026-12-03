-- Promociones por comercio
CREATE TABLE promotion (
    id bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    name varchar(255) NOT NULL,
    -- Coincide con el enum DiscountType de Java: PERCENT | FIXED
    discount_type varchar(255) NOT NULL CHECK (discount_type IN ('PERCENT', 'FIXED')),
    discount_value numeric(10,2) NOT NULL,
    starts_on date NOT NULL,
    ends_on date NOT NULL,
    start_time time,
    end_time time,
    active boolean NOT NULL DEFAULT true,
    comercio_id bigint NOT NULL REFERENCES comercio (id)
);

CREATE INDEX ix_promotion_comercio ON promotion (comercio_id);
ALTER TABLE promotion ADD CONSTRAINT promotion_id_comercio_key UNIQUE (id, comercio_id);

-- Dias de la semana de la promocion (1 = lunes). Vacio = todos los dias.
CREATE TABLE promotion_weekday (
    promotion_id bigint NOT NULL REFERENCES promotion (id) ON DELETE CASCADE,
    weekday integer NOT NULL CHECK (weekday BETWEEN 1 AND 7),
    PRIMARY KEY (promotion_id, weekday)
);

-- Servicios alcanzados. Vacio = todos los servicios.
CREATE TABLE promotion_service (
    promotion_id bigint NOT NULL REFERENCES promotion (id) ON DELETE CASCADE,
    service_id bigint NOT NULL REFERENCES service (id) ON DELETE CASCADE,
    PRIMARY KEY (promotion_id, service_id)
);

CREATE INDEX ix_promotion_service_service ON promotion_service (service_id);

-- Promocion aplicada al reservar un turno (la columna todavia no existia)
ALTER TABLE appointment ADD COLUMN promotion_id bigint;
ALTER TABLE appointment ADD CONSTRAINT appointment_promotion_comercio_fk
    FOREIGN KEY (promotion_id, comercio_id) REFERENCES promotion (id, comercio_id);
CREATE INDEX ix_appointment_promotion ON appointment (promotion_id);

-- Al marcar el turno como atendido (CONFIRMED) se copia la comision del barbero.
-- Debe ser BEFORE UPDATE: un trigger AFTER no puede modificar la fila guardada.
CREATE OR REPLACE FUNCTION appointment_commission_on_attended()
RETURNS TRIGGER AS $$
BEGIN
    SELECT b.commission_pct INTO NEW.commission_pct
    FROM barber b
    WHERE b.id = NEW.barber_id AND b.comercio_id = NEW.comercio_id;
    RETURN NEW;
END;
$$ LANGUAGE plpgsql;

CREATE TRIGGER appointment_commission_trigger
    BEFORE UPDATE ON appointment
    FOR EACH ROW
    WHEN (NEW.status = 'CONFIRMED' AND OLD.status <> 'CONFIRMED')
    EXECUTE FUNCTION appointment_commission_on_attended();
