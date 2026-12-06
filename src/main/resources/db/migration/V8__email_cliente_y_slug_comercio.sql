-- Email del cliente y slug del comercio.
--
-- 1) customer.email: nullable porque los clientes existentes no lo tienen; la
--    obligatoriedad se exige en la API (solo al crear un cliente nuevo desde la
--    reserva publica). Sin indice unico: la identidad del cliente sigue siendo
--    UNIQUE (comercio_id, phone).
-- 2) comercio.slug: identificador legible usado por las rutas publicas
--    (/api/v1/{slug}/...). Se completa desde el nombre de cada comercio.

ALTER TABLE customer ADD COLUMN email varchar(254);
ALTER TABLE customer ADD CONSTRAINT customer_email_lower_chk
    CHECK (email IS NULL OR email = lower(email));

-- Los telefonos guardados con formato ("+54 9 261 555-1234") se normalizan a
-- digitos para que coincidan con lo que normaliza la API. Se omite el UPDATE si
-- el valor normalizado ya existe en ese comercio (respeta el UNIQUE).
UPDATE customer c
SET phone = regexp_replace(c.phone, '[^0-9]', '', 'g')
WHERE regexp_replace(c.phone, '[^0-9]', '', 'g') <> c.phone
  AND regexp_replace(c.phone, '[^0-9]', '', 'g') <> ''
  AND NOT EXISTS (
      SELECT 1 FROM customer o
      WHERE o.comercio_id = c.comercio_id
        AND o.id <> c.id
        AND o.phone = regexp_replace(c.phone, '[^0-9]', '', 'g')
  );

ALTER TABLE comercio ADD COLUMN slug varchar(60);

-- Slug a partir del nombre: minusculas, sin acentos, separado por guiones.
-- Si dos comercios comparten nombre, el segundo agrega su id para desempatar.
UPDATE comercio c
SET slug = t.base || CASE WHEN t.orden = 1 THEN '' ELSE '-' || c.id END
FROM (
    SELECT id,
           coalesce(nullif(trim(both '-' FROM regexp_replace(
               lower(translate(nombre, 'áéíóúüñÁÉÍÓÚÜÑ', 'aeiouunAEIOUUN')),
               '[^a-z0-9]+', '-', 'g')), ''), 'comercio-' || id) AS base,
           row_number() OVER (PARTITION BY coalesce(nullif(trim(both '-' FROM regexp_replace(
               lower(translate(nombre, 'áéíóúüñÁÉÍÓÚÜÑ', 'aeiouunAEIOUUN')),
               '[^a-z0-9]+', '-', 'g')), ''), 'comercio-' || id) ORDER BY id) AS orden
    FROM comercio
) t
WHERE c.id = t.id;

ALTER TABLE comercio ALTER COLUMN slug SET NOT NULL;
ALTER TABLE comercio ADD CONSTRAINT comercio_slug_key UNIQUE (slug);
ALTER TABLE comercio ADD CONSTRAINT comercio_slug_format_chk
    CHECK (slug ~ '^[a-z0-9]+(-[a-z0-9]+)*$');
