-- Email de contacto del turno.
--
-- El email deja de ser un dato del cliente y pasa a ser un dato del turno: es la
-- direccion a la que se mandan las confirmaciones y recordatorios de ESE turno y
-- la llave con la que "Ver mis turnos" decide que turnos mostrar. Un mismo
-- telefono puede tener turnos pedidos con emails distintos y cada uno solo debe
-- ver los suyos.
--
-- Nullable porque los turnos historicos no tienen email propio; la API lo exige
-- para todo turno nuevo. Se copia el email del cliente para no dejar sin
-- destinatario a los turnos ya cargados.
ALTER TABLE appointment ADD COLUMN contact_email varchar(254);

UPDATE appointment a
SET contact_email = c.email
FROM customer c
WHERE c.id = a.customer_id
  AND c.email IS NOT NULL;

-- Mismo canon que customer.email: minusculas, para que la busqueda exacta de
-- "Ver mis turnos" coincida con el email normalizado por la API.
ALTER TABLE appointment ADD CONSTRAINT appointment_email_lower_chk
    CHECK (contact_email IS NULL OR contact_email = lower(contact_email));
