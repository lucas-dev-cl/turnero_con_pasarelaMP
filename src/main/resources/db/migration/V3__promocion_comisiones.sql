-- Comision: la del local es 100 - commission_pct (no se guarda)
ALTER TABLE barber ADD COLUMN commission_pct numeric(5,2) NOT NULL DEFAULT 50
  CHECK (commission_pct BETWEEN 0 AND 100);

CREATE TABLE promotion (
  id bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
  name text NOT NULL,
  discount_type text NOT NULL CHECK (discount_type IN ('PERCENT','FIXED')),
  discount_value numeric(10,2) NOT NULL CHECK (discount_value > 0),
  starts_on date NOT NULL,
  ends_on date NOT NULL,
  start_time time,
  end_time time,
  active boolean NOT NULL DEFAULT true,
  CHECK (ends_on >= starts_on),
  CHECK (discount_type <> 'PERCENT' OR discount_value <= 100),
  CHECK ((start_time IS NULL AND end_time IS NULL)
      OR (start_time IS NOT NULL AND end_time IS NOT NULL AND end_time > start_time))
);
-- Sin filas = todos los dias / todos los servicios
CREATE TABLE promotion_weekday (
  promotion_id bigint NOT NULL REFERENCES promotion ON DELETE CASCADE,
  weekday int NOT NULL CHECK (weekday BETWEEN 1 AND 7),
  PRIMARY KEY (promotion_id, weekday)
);
CREATE TABLE promotion_service (
  promotion_id bigint NOT NULL REFERENCES promotion ON DELETE CASCADE,
  service_id bigint NOT NULL REFERENCES service,
  PRIMARY KEY (promotion_id, service_id)
);

ALTER TABLE appointment
  ADD COLUMN promotion_id bigint REFERENCES promotion,
  ADD COLUMN discount_amount numeric(10,2) NOT NULL DEFAULT 0,
  ADD COLUMN discount_reason text,
  ADD COLUMN commission_pct numeric(5,2) CHECK (commission_pct BETWEEN 0 AND 100),
  ADD CONSTRAINT appointment_discount_range CHECK (discount_amount >= 0 AND discount_amount <= price),
  -- promocion: sin motivo manual; descuento manual: motivo obligatorio
  ADD CONSTRAINT appointment_discount_origin CHECK (
       (promotion_id IS NOT NULL AND discount_reason IS NULL)
    OR (promotion_id IS NULL AND (discount_amount = 0) = (discount_reason IS NULL)));

-- Turnos ya completados (asume el porcentaje actual)
UPDATE appointment a SET commission_pct = b.commission_pct
FROM barber b WHERE b.id = a.barber_id AND a.status = 'COMPLETED';

ALTER TABLE appointment ADD CONSTRAINT appointment_completed_commission
  CHECK (status <> 'COMPLETED' OR commission_pct IS NOT NULL);

-- Trigger: copia el porcentaje del barbero al completar el turno
CREATE FUNCTION set_appointment_commission() RETURNS trigger LANGUAGE plpgsql AS $$
BEGIN
  SELECT commission_pct INTO NEW.commission_pct FROM barber WHERE id = NEW.barber_id;
  RETURN NEW;
END $$;

CREATE TRIGGER appointment_commission_on_complete
BEFORE UPDATE OF status ON appointment
FOR EACH ROW
WHEN (NEW.status = 'COMPLETED' AND OLD.status IS DISTINCT FROM 'COMPLETED')
EXECUTE FUNCTION set_appointment_commission();

CREATE INDEX appointment_promotion_idx ON appointment (promotion_id);
CREATE INDEX promotion_service_service_idx ON promotion_service (service_id);