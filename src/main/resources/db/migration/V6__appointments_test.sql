-- Citas de prueba para probar el endpoint de earnings
-- Fechas desde el 10 de noviembre hasta hoy, status COMPLETED

-- Clientes de prueba
INSERT INTO customer (name, phone) VALUES
('Juan Cliente', '5491112345678'),
('María Cliente', '5491198765432'),
('Pedro Cliente', '5491134567890')
ON CONFLICT (phone) DO NOTHING;

-- Citas para Carlos (barber_id=1) - Corte Clásico (service_id=1)
INSERT INTO appointment (barber_id, service_id, customer_id, starts_at, ends_at, status, source, price, discount_amount, commission_pct)
SELECT 
    1, 
    1, 
    c.id,
    (date '2026-11-10' + (n || ' days')::interval + time '10:00') AT TIME ZONE 'America/Argentina/Buenos_Aires',
    (date '2026-11-10' + (n || ' days')::interval + time '10:30') AT TIME ZONE 'America/Argentina/Buenos_Aires',
    'COMPLETED',
    'WEB',
    1500.00,
    0,
    50
FROM customer c, generate_series(0, 18) n
WHERE c.phone = '5491112345678'
AND (date '2026-11-10' + (n || ' days')::interval)::date <= CURRENT_DATE;

-- Citas para María (barber_id=2) - Tinte (service_id=5)
INSERT INTO appointment (barber_id, service_id, customer_id, starts_at, ends_at, status, source, price, discount_amount, discount_reason, commission_pct)
SELECT
    2,
    5,
    c.id,
    (date '2026-11-10' + (n || ' days')::interval + time '14:00') AT TIME ZONE 'America/Argentina/Buenos_Aires',
    (date '2026-11-10' + (n || ' days')::interval + time '15:30') AT TIME ZONE 'America/Argentina/Buenos_Aires',
    'COMPLETED',
    'WEB',
    5000.00,
    500.00,
    'Descuento manual de prueba',
    40
FROM customer c, generate_series(0, 18) n
WHERE c.phone = '5491198765432'
AND (date '2026-11-10' + (n || ' days')::interval)::date <= CURRENT_DATE;

-- Citas para Juan (barber_id=3) - Corte + Barba (service_id=4)
INSERT INTO appointment (barber_id, service_id, customer_id, starts_at, ends_at, status, source, price, discount_amount, commission_pct)
SELECT 
    3, 
    4, 
    c.id,
    (date '2026-11-10' + (n || ' days')::interval + time '16:00') AT TIME ZONE 'America/Argentina/Buenos_Aires',
    (date '2026-11-10' + (n || ' days')::interval + time '17:00') AT TIME ZONE 'America/Argentina/Buenos_Aires',
    'COMPLETED',
    'WEB',
    3000.00,
    0,
    60
FROM customer c, generate_series(0, 18) n
WHERE c.phone = '5491134567890'
AND (date '2026-11-10' + (n || ' days')::interval)::date <= CURRENT_DATE;
