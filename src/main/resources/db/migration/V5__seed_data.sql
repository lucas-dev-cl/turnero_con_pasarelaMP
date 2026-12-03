-- Seed data para la base de datos de Turnero (version multitenant)
-- Todos los datos pertenecen al comercio con id = 1

-- 1. Configuracion del negocio
INSERT INTO business_settings (comercio_id, slot_interval_min, min_notice_min, max_days_ahead, cancel_notice_min)
VALUES (1, 15, 60, 30, 120)
ON CONFLICT (comercio_id) DO NOTHING;

-- 2. Usuarios administradores (password: "password123")
INSERT INTO app_user (email, password_hash, comercio_id) VALUES
('admin@turnero.com', '$2a$12$pTsWHrpffc/5tGLSVa/9peTv./E.dhX8JEY0CL1qZdgLJDTJ/kQvi', 1),
('gerente@turnero.com', '$2a$12$pTsWHrpffc/5tGLSVa/9peTv./E.dhX8JEY0CL1qZdgLJDTJ/kQvi', 1)
ON CONFLICT (email) DO NOTHING;

-- 3. Servicios
INSERT INTO service (id, name, duration_min, price, active, comercio_id)
OVERRIDING SYSTEM VALUE
VALUES
(1, 'Corte Clasico', 30, 1500.00, true, 1),
(2, 'Corte Premium', 45, 2500.00, true, 1),
(3, 'Barba', 20, 1000.00, true, 1),
(4, 'Corte + Barba', 50, 3000.00, true, 1),
(5, 'Tinte', 90, 5000.00, true, 1),
(6, 'Peinado', 40, 2000.00, true, 1),
(7, 'Lavado', 15, 500.00, true, 1)
ON CONFLICT (id, comercio_id) DO NOTHING;

-- 4. Barberos
INSERT INTO barber (id, name, active, commission_pct, comercio_id)
OVERRIDING SYSTEM VALUE
VALUES
(1, 'Carlos Rodriguez', true, 50.00, 1),
(2, 'Maria Gonzalez', true, 50.00, 1),
(3, 'Juan Perez', true, 50.00, 1),
(4, 'Ana Lopez', false, 50.00, 1)
ON CONFLICT (id, comercio_id) DO NOTHING;

-- 5. Asignacion de servicios a barberos
INSERT INTO barber_service (barber_id, service_id, active) VALUES
(1, 1, true), (1, 2, true), (1, 3, true), (1, 4, true),
(2, 1, true), (2, 5, true), (2, 6, true), (2, 7, true),
(3, 1, true), (3, 2, true), (3, 3, true), (3, 4, true), (3, 5, true), (3, 6, true), (3, 7, true)
ON CONFLICT (barber_id, service_id) DO NOTHING;

-- 6. Horarios de trabajo
INSERT INTO working_hours (barber_id, weekday, start_time, end_time) VALUES
(1, 1, '09:00', '18:00'), (1, 2, '09:00', '18:00'), (1, 3, '09:00', '18:00'), (1, 4, '09:00', '18:00'), (1, 5, '09:00', '18:00'), (1, 6, '09:00', '14:00'),
(2, 2, '10:00', '19:00'), (2, 3, '10:00', '19:00'), (2, 4, '10:00', '19:00'), (2, 5, '10:00', '19:00'), (2, 6, '10:00', '18:00'),
(3, 1, '08:00', '20:00'), (3, 2, '08:00', '20:00'), (3, 3, '08:00', '20:00'), (3, 4, '08:00', '20:00'), (3, 5, '08:00', '20:00'), (3, 6, '08:00', '18:00')
ON CONFLICT DO NOTHING;

-- 7. Ausencias/francos (barber_id nulo = feriado de todo el comercio)
INSERT INTO time_off (barber_id, starts_at, ends_at, reason, comercio_id) VALUES
(1, '2025-01-15 00:00:00-03:00', '2025-01-20 23:59:59-03:00', 'Vacaciones', 1),
(2, '2025-02-07 00:00:00-03:00', '2025-02-07 23:59:59-03:00', 'Dia libre', 1),
(NULL, '2025-12-25 00:00:00-03:00', '2025-12-25 23:59:59-03:00', 'Navidad', 1),
(NULL, '2026-01-01 00:00:00-03:00', '2026-01-01 23:59:59-03:00', 'Ano Nuevo', 1)
ON CONFLICT DO NOTHING;

-- 8. Clientes
INSERT INTO customer (id, name, phone, comercio_id)
OVERRIDING SYSTEM VALUE
VALUES
(1, 'Roberto Garcia', '1198765432', 1),
(2, 'Laura Martinez', '1198765433', 1),
(3, 'Diego Fernandez', '1198765434', 1),
(4, 'Sofia Rodriguez', '1198765435', 1),
(5, 'Miguel Lopez', '1198765436', 1),
(6, 'Carolina Sanchez', '1198765437', 1),
(7, 'Pablo Diaz', '1198765438', 1),
(8, 'Valentina Ruiz', '1198765439', 1)
ON CONFLICT (id, comercio_id) DO NOTHING;

-- 9. Citas/turnos. Los CONFIRMED son turnos ya atendidos: llevan la comision copiada.
INSERT INTO appointment (id, barber_id, service_id, customer_id, comercio_id, starts_at, ends_at, status, source, price, commission_pct, manage_token, created_at)
OVERRIDING SYSTEM VALUE
VALUES
(1, 1, 1, 1, 1, '2025-02-10 10:00:00-03:00', '2025-02-10 10:30:00-03:00', 'CONFIRMED', 'WEB', 1500.00, 50.00, '550e8400-e29b-41d4-a716-446655440000', '2025-02-01 10:00:00-03:00'),
(2, 2, 5, 2, 1, '2025-02-10 14:00:00-03:00', '2025-02-10 15:30:00-03:00', 'CONFIRMED', 'WEB', 5000.00, 50.00, '550e8400-e29b-41d4-a716-446655440001', '2025-02-01 11:00:00-03:00'),
(3, 3, 4, 3, 1, '2025-02-11 09:00:00-03:00', '2025-02-11 09:50:00-03:00', 'CONFIRMED', 'WEB', 3000.00, 50.00, '550e8400-e29b-41d4-a716-446655440002', '2025-02-01 12:00:00-03:00'),
(4, 1, 3, 4, 1, '2025-02-11 11:00:00-03:00', '2025-02-11 11:20:00-03:00', 'CONFIRMED', 'ADMIN', 1000.00, 50.00, '550e8400-e29b-41d4-a716-446655440003', '2025-02-01 13:00:00-03:00'),
(5, 2, 1, 5, 1, '2025-02-05 16:00:00-03:00', '2025-02-05 16:30:00-03:00', 'COMPLETED', 'WEB', 1500.00, NULL, '550e8400-e29b-41d4-a716-446655440004', '2025-02-01 14:00:00-03:00'),
(6, 3, 2, 6, 1, '2025-02-08 10:00:00-03:00', '2025-02-08 10:45:00-03:00', 'CANCELLED', 'WEB', 2500.00, NULL, '550e8400-e29b-41d4-a716-446655440005', '2025-02-01 15:00:00-03:00'),
(7, 1, 4, 7, 1, '2025-02-06 15:00:00-03:00', '2025-02-06 15:50:00-03:00', 'NO_SHOW', 'WEB', 3000.00, NULL, '550e8400-e29b-41d4-a716-446655440006', '2025-02-01 16:00:00-03:00'),
(8, 3, 6, 8, 1, '2025-02-12 13:00:00-03:00', '2025-02-12 13:40:00-03:00', 'CONFIRMED', 'WHATSAPP', 2000.00, 50.00, '550e8400-e29b-41d4-a716-446655440007', '2025-02-01 17:00:00-03:00')
ON CONFLICT (id, comercio_id) DO NOTHING;

-- 10. Sincronizar las secuencias de identidad: al insertar ids explicitos
--     con OVERRIDING SYSTEM VALUE, la secuencia no avanza y el siguiente
--     INSERT automatico fallaria con "duplicate key".
SELECT setval(pg_get_serial_sequence('service', 'id'), (SELECT max(id) FROM service));
SELECT setval(pg_get_serial_sequence('barber', 'id'), (SELECT max(id) FROM barber));
SELECT setval(pg_get_serial_sequence('customer', 'id'), (SELECT max(id) FROM customer));
SELECT setval(pg_get_serial_sequence('appointment', 'id'), (SELECT max(id) FROM appointment));
