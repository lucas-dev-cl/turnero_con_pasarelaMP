-- Modelo de estados del turno:
--   COMPLETED = pendiente (el cliente reservó, todavía no se atendió ni se pagó)
--   CONFIRMED = atendido y cobrado
-- Antes era al revés, así que hay que invertir los datos existentes y mover la comisión.

-- 1) Sacar el trigger y el CHECK que ataban la comisión a COMPLETED.
DROP TRIGGER appointment_commission_on_complete ON appointment;
ALTER TABLE appointment DROP CONSTRAINT appointment_completed_commission;

-- 2) Intercambiar los estados históricos en una sola pasada (el CASE se evalúa sobre el valor
--    viejo de cada fila), para que cada turno conserve su significado real.
UPDATE appointment
SET status = CASE status
    WHEN 'CONFIRMED' THEN 'COMPLETED'
    WHEN 'COMPLETED' THEN 'CONFIRMED'
    ELSE status
  END
WHERE status IN ('CONFIRMED', 'COMPLETED');

-- 3) Todo turno nuevo nace pendiente.
ALTER TABLE appointment ALTER COLUMN status SET DEFAULT 'COMPLETED';

-- 4) Los turnos ya atendidos (ahora CONFIRMED) necesitan su porcentaje de comisión.
UPDATE appointment a
SET commission_pct = b.commission_pct
FROM barber b
WHERE b.id = a.barber_id
  AND a.status = 'CONFIRMED'
  AND a.commission_pct IS NULL;

-- 5) La comisión sólo existe para turnos atendidos.
ALTER TABLE appointment ADD CONSTRAINT appointment_confirmed_commission
  CHECK (status <> 'CONFIRMED' OR commission_pct IS NOT NULL);

-- 6) Trigger: copia el porcentaje del barbero al marcar el turno como atendido.
CREATE TRIGGER appointment_commission_on_attended
BEFORE UPDATE OF status ON appointment
FOR EACH ROW
WHEN (NEW.status = 'CONFIRMED' AND OLD.status IS DISTINCT FROM 'CONFIRMED')
EXECUTE FUNCTION set_appointment_commission();
