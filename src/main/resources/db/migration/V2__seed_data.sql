-- Seed data para la base de datos de Turnero
-- Este script inserta datos de prueba respetando todas las relaciones y FKs

-- 1. Configuración del negocio (ya existe en V1, actualizamos valores)
UPDATE business_settings 
SET slot_interval_min = 15,
    min_notice_min = 60,
    max_days_ahead = 30,
    cancel_notice_min = 120
WHERE id = 1;

-- 2. Usuarios administradores
-- Password: "password123" (bcrypt hash)
INSERT INTO app_user (email, password_hash) VALUES
('admin@turnero.com', '$2a$12$pTsWHrpffc/5tGLSVa/9peTv./E.dhX8JEY0CL1qZdgLJDTJ/kQvi'),
('gerente@turnero.com', '$2a$12$pTsWHrpffc/5tGLSVa/9peTv./E.dhX8JEY0CL1qZdgLJDTJ/kQvi');

-- 3. Servicios ofrecidos
INSERT INTO service (name, duration_min, price, active) VALUES
('Corte Clásico', 30, 1500.00, true),
('Corte Premium', 45, 2500.00, true),
('Barba', 20, 1000.00, true),
('Corte + Barba', 50, 3000.00, true),
('Tinte', 90, 5000.00, true),
('Peinado', 40, 2000.00, true),
('Lavado', 15, 500.00, true);

-- 4. Barberos
INSERT INTO barber (name, active) VALUES
('Carlos Rodríguez', true),
('María González', true),
('Juan Pérez', true),
('Ana López', false);  -- Barbero inactivo de ejemplo

-- 5. Asignación de servicios a barberos (barber_service)
-- Carlos: Corte Clásico, Corte Premium, Barba, Corte + Barba
INSERT INTO barber_service (barber_id, service_id, active) VALUES
(1, 1, true),  -- Carlos - Corte Clásico
(1, 2, true),  -- Carlos - Corte Premium
(1, 3, true),  -- Carlos - Barba
(1, 4, true);  -- Carlos - Corte + Barba

-- María: Corte Clásico, Tinte, Peinado, Lavado
INSERT INTO barber_service (barber_id, service_id, active) VALUES
(2, 1, true),  -- María - Corte Clásico
(2, 5, true),  -- María - Tinte
(2, 6, true),  -- María - Peinado
(2, 7, true);  -- María - Lavado

-- Juan: Todos los servicios
INSERT INTO barber_service (barber_id, service_id, active) VALUES
(3, 1, true),  -- Juan - Corte Clásico
(3, 2, true),  -- Juan - Corte Premium
(3, 3, true),  -- Juan - Barba
(3, 4, true),  -- Juan - Corte + Barba
(3, 5, true),  -- Juan - Tinte
(3, 6, true),  -- Juan - Peinado
(3, 7, true);  -- Juan - Lavado

-- 6. Horarios de trabajo de los barberos (working_hours)
-- Carlos: Lunes a Viernes 9:00-18:00, Sábados 9:00-14:00
INSERT INTO working_hours (barber_id, weekday, start_time, end_time) VALUES
(1, 1, '09:00', '18:00'),  -- Lunes
(1, 2, '09:00', '18:00'),  -- Martes
(1, 3, '09:00', '18:00'),  -- Miércoles
(1, 4, '09:00', '18:00'),  -- Jueves
(1, 5, '09:00', '18:00'),  -- Viernes
(1, 6, '09:00', '14:00');  -- Sábado

-- María: Martes a Sábado 10:00-19:00
INSERT INTO working_hours (barber_id, weekday, start_time, end_time) VALUES
(2, 2, '10:00', '19:00'),  -- Martes
(2, 3, '10:00', '19:00'),  -- Miércoles
(2, 4, '10:00', '19:00'),  -- Jueves
(2, 5, '10:00', '19:00'),  -- Viernes
(2, 6, '10:00', '18:00');  -- Sábado

-- Juan: Lunes a Sábado 8:00-20:00
INSERT INTO working_hours (barber_id, weekday, start_time, end_time) VALUES
(3, 1, '08:00', '20:00'),  -- Lunes
(3, 2, '08:00', '20:00'),  -- Martes
(3, 3, '08:00', '20:00'),  -- Miércoles
(3, 4, '08:00', '20:00'),  -- Jueves
(3, 5, '08:00', '20:00'),  -- Viernes
(3, 6, '08:00', '18:00');  -- Sábado

-- 7. Ausencias/francos de barberos (time_off)
-- Carlos tiene vacaciones en enero
INSERT INTO time_off (barber_id, starts_at, ends_at, reason) VALUES
(1, '2025-01-15 00:00:00-03:00', '2025-01-20 23:59:59-03:00', 'Vacaciones');

-- María tiene un día libre el próximo viernes
INSERT INTO time_off (barber_id, starts_at, ends_at, reason) VALUES
(2, '2025-02-07 00:00:00-03:00', '2025-02-07 23:59:59-03:00', 'Día libre');

-- Cierre general del negocio (barber_id = NULL)
INSERT INTO time_off (barber_id, starts_at, ends_at, reason) VALUES
(NULL, '2025-12-25 00:00:00-03:00', '2025-12-25 23:59:59-03:00', 'Navidad'),
(NULL, '2026-01-01 00:00:00-03:00', '2026-01-01 23:59:59-03:00', 'Año Nuevo');

-- 8. Clientes
INSERT INTO customer (name, phone) VALUES
('Roberto García', '1198765432'),
('Laura Martínez', '1198765433'),
('Diego Fernández', '1198765434'),
('Sofía Rodríguez', '1198765435'),
('Miguel López', '1198765436'),
('Carolina Sánchez', '1198765437'),
('Pablo Díaz', '1198765438'),
('Valentina Ruiz', '1198765439');

-- 9. Citas/turnos (appointment)
-- Citas futuras para pruebas
INSERT INTO appointment (barber_id, service_id, customer_id, starts_at, ends_at, status, source, price, manage_token, created_at) VALUES
-- Cita de Roberto con Carlos para Corte Clásico
(1, 1, 1, '2025-02-10 10:00:00-03:00', '2025-02-10 10:30:00-03:00', 'CONFIRMED', 'WEB', 1500.00, '550e8400-e29b-41d4-a716-446655440000', '2025-02-01 10:00:00-03:00'),
-- Cita de Laura con María para Tinte
(2, 5, 2, '2025-02-10 14:00:00-03:00', '2025-02-10 15:30:00-03:00', 'CONFIRMED', 'WEB', 5000.00, '550e8400-e29b-41d4-a716-446655440001', '2025-02-01 11:00:00-03:00'),
-- Cita de Diego con Juan para Corte + Barba
(3, 4, 3, '2025-02-11 09:00:00-03:00', '2025-02-11 09:50:00-03:00', 'CONFIRMED', 'WEB', 3000.00, '550e8400-e29b-41d4-a716-446655440002', '2025-02-01 12:00:00-03:00'),
-- Cita de Sofía con Carlos para Barba
(1, 3, 4, '2025-02-11 11:00:00-03:00', '2025-02-11 11:20:00-03:00', 'CONFIRMED', 'ADMIN', 1000.00, '550e8400-e29b-41d4-a716-446655440003', '2025-02-01 13:00:00-03:00'),
-- Cita completada de Miguel con María
(2, 1, 5, '2025-02-05 16:00:00-03:00', '2025-02-05 16:30:00-03:00', 'COMPLETED', 'WEB', 1500.00, '550e8400-e29b-41d4-a716-446655440004', '2025-02-01 14:00:00-03:00'),
-- Cita cancelada de Carolina con Juan
(3, 2, 6, '2025-02-08 10:00:00-03:00', '2025-02-08 10:45:00-03:00', 'CANCELLED', 'WEB', 2500.00, '550e8400-e29b-41d4-a716-446655440005', '2025-02-01 15:00:00-03:00'),
-- Cita no-show de Pablo con Carlos
(1, 4, 7, '2025-02-06 15:00:00-03:00', '2025-02-06 15:50:00-03:00', 'NO_SHOW', 'WEB', 3000.00, '550e8400-e29b-41d4-a716-446655440006', '2025-02-01 16:00:00-03:00'),
-- Cita futura de Valentina con Juan para Peinado
(3, 6, 8, '2025-02-12 13:00:00-03:00', '2025-02-12 13:40:00-03:00', 'CONFIRMED', 'WHATSAPP', 2000.00, '550e8400-e29b-41d4-a716-446655440007', '2025-02-01 17:00:00-03:00');
