-- =====================================================================
-- CoWorkHub - Datos de prueba
-- Se ejecuta solo al arrancar porque spring.jpa.hibernate.ddl-auto=create
-- Las fechas se calculan desde HOY (CURDATE()) para que las reservas
-- futuras sigan siendo futuras sin importar cuándo se ejecute.
-- =====================================================================

-- ---------- SEDES (2) ----------
INSERT INTO locations (id, name, city, address, opening_time, closing_time) VALUES (1, 'Sede Centro', 'Bogotá', 'Calle 19 # 5-30', '07:00:00', '21:00:00');
INSERT INTO locations (id, name, city, address, opening_time, closing_time) VALUES (2, 'Sede Norte', 'Bogotá', 'Carrera 15 # 93-60', '08:00:00', '20:00:00');

-- ---------- EQUIPAMIENTO (4) ----------
INSERT INTO equipment (id, name) VALUES (1, 'Proyector');
INSERT INTO equipment (id, name) VALUES (2, 'Pizarra');
INSERT INTO equipment (id, name) VALUES (3, 'Televisor 55 pulgadas');
INSERT INTO equipment (id, name) VALUES (4, 'Kit de videoconferencia');

-- ---------- SALAS (6, una inactiva) ----------
INSERT INTO rooms (id, name, type, capacity, hourly_rate, active, location_id) VALUES (1, 'Sala Andes', 'MEETING_ROOM', 8, 50000.00, true, 1);
INSERT INTO rooms (id, name, type, capacity, hourly_rate, active, location_id) VALUES (2, 'Oficina Caribe', 'PRIVATE_OFFICE', 4, 40000.00, true, 1);
INSERT INTO rooms (id, name, type, capacity, hourly_rate, active, location_id) VALUES (3, 'Escritorio Flex A', 'DESK', 1, 10000.00, true, 1);
INSERT INTO rooms (id, name, type, capacity, hourly_rate, active, location_id) VALUES (4, 'Sala Pacífico', 'MEETING_ROOM', 12, 70000.00, true, 2);
INSERT INTO rooms (id, name, type, capacity, hourly_rate, active, location_id) VALUES (5, 'Oficina Amazonas', 'PRIVATE_OFFICE', 6, 45000.00, true, 2);
INSERT INTO rooms (id, name, type, capacity, hourly_rate, active, location_id) VALUES (6, 'Sala Orinoco', 'MEETING_ROOM', 10, 60000.00, false, 2);

-- ---------- EQUIPAMIENTO DE CADA SALA (tabla intermedia) ----------
INSERT INTO room_equipment (room_id, equipment_id) VALUES (1, 1);
INSERT INTO room_equipment (room_id, equipment_id) VALUES (1, 2);
INSERT INTO room_equipment (room_id, equipment_id) VALUES (1, 4);
INSERT INTO room_equipment (room_id, equipment_id) VALUES (2, 2);
INSERT INTO room_equipment (room_id, equipment_id) VALUES (4, 1);
INSERT INTO room_equipment (room_id, equipment_id) VALUES (4, 2);
INSERT INTO room_equipment (room_id, equipment_id) VALUES (4, 3);
INSERT INTO room_equipment (room_id, equipment_id) VALUES (4, 4);
INSERT INTO room_equipment (room_id, equipment_id) VALUES (5, 3);
INSERT INTO room_equipment (room_id, equipment_id) VALUES (6, 1);
INSERT INTO room_equipment (room_id, equipment_id) VALUES (6, 2);

-- ---------- SERVICIOS ADICIONALES (3) ----------
INSERT INTO additional_services (id, name, unit_price) VALUES (1, 'Café', 5000.00);
INSERT INTO additional_services (id, name, unit_price) VALUES (2, 'Almuerzo', 25000.00);
INSERT INTO additional_services (id, name, unit_price) VALUES (3, 'Paquete de impresiones', 8000.00);

-- ---------- PLANES (3) ----------
INSERT INTO membership_plans (id, name, included_hours_per_month, overage_discount, max_active_bookings) VALUES (1, 'Básico', 10, 0.00, 2);
INSERT INTO membership_plans (id, name, included_hours_per_month, overage_discount, max_active_bookings) VALUES (2, 'Profesional', 30, 15.00, 5);
INSERT INTO membership_plans (id, name, included_hours_per_month, overage_discount, max_active_bookings) VALUES (3, 'Empresarial', 80, 25.00, 10);

-- ---------- MIEMBROS (5, uno suspendido) ----------
INSERT INTO members (id, document_number, full_name, email, status, plan_id) VALUES (1, '1012345678', 'Ana Gómez', 'ana.gomez@correo.com', 'ACTIVE', 1);
INSERT INTO members (id, document_number, full_name, email, status, plan_id) VALUES (2, '1023456789', 'Luis Pérez', 'luis.perez@correo.com', 'ACTIVE', 2);
INSERT INTO members (id, document_number, full_name, email, status, plan_id) VALUES (3, '1034567890', 'María Rodríguez', 'maria.rodriguez@correo.com', 'ACTIVE', 3);
INSERT INTO members (id, document_number, full_name, email, status, plan_id) VALUES (4, '1045678901', 'Carlos Díaz', 'carlos.diaz@correo.com', 'SUSPENDED', 1);
INSERT INTO members (id, document_number, full_name, email, status, plan_id) VALUES (5, '1056789012', 'Sofía Martínez', 'sofia.martinez@correo.com', 'ACTIVE', 2);

-- ---------- USUARIOS (4) - contraseñas en BCrypt ----------
-- admin / admin123          (ADMIN, sin miembro)
-- recepcion / recepcion123  (RECEPTIONIST, sin miembro)
-- ana / ana123              (MEMBER -> Ana Gómez)
-- luis / luis123            (MEMBER -> Luis Pérez)
INSERT INTO user_accounts (id, username, password, role, member_id) VALUES (1, 'admin', '$2a$10$21/PiFWPcpstZUlM5D2m0eYAlSv9djN8JSJ6NrCCKLVA5MYiQPOnC', 'ADMIN', NULL);
INSERT INTO user_accounts (id, username, password, role, member_id) VALUES (2, 'recepcion', '$2a$10$utHc9TpxZBYx0FbwGnARZ.5GQQ6nmpuSQmSjr5xioKzYB6190Bryq', 'RECEPTIONIST', NULL);
INSERT INTO user_accounts (id, username, password, role, member_id) VALUES (3, 'ana', '$2a$10$lre3aprpNQFcAf1vsJkYBeRBKapwYKyChIauiFWjph10T5FOZJ1py', 'MEMBER', 1);
INSERT INTO user_accounts (id, username, password, role, member_id) VALUES (4, 'luis', '$2a$10$iKnT74Jv9yQfEsnOTlIc3.NFkUkfYm1TDIxyVkLEuoVpOtRBgyXOy', 'MEMBER', 2);

-- ---------- RESERVAS (15, en distintos estados) ----------
-- Pasadas
INSERT INTO bookings (id, start_time, end_time, attendees, status, room_cost, services_cost, total_cost, cancellation_fee, room_id, member_id) VALUES (1, TIMESTAMP(CURDATE() - INTERVAL 10 DAY, '09:00:00'), TIMESTAMP(CURDATE() - INTERVAL 10 DAY, '11:00:00'), 4, 'COMPLETED', 0.00, 20000.00, 20000.00, 0.00, 1, 1);
INSERT INTO bookings (id, start_time, end_time, attendees, status, room_cost, services_cost, total_cost, cancellation_fee, room_id, member_id) VALUES (2, TIMESTAMP(CURDATE() - INTERVAL 7 DAY, '14:00:00'), TIMESTAMP(CURDATE() - INTERVAL 7 DAY, '16:00:00'), 8, 'COMPLETED', 0.00, 200000.00, 200000.00, 0.00, 4, 2);
INSERT INTO bookings (id, start_time, end_time, attendees, status, room_cost, services_cost, total_cost, cancellation_fee, room_id, member_id) VALUES (3, TIMESTAMP(CURDATE() - INTERVAL 5 DAY, '10:00:00'), TIMESTAMP(CURDATE() - INTERVAL 5 DAY, '12:00:00'), 3, 'COMPLETED', 0.00, 0.00, 0.00, 0.00, 2, 3);
INSERT INTO bookings (id, start_time, end_time, attendees, status, room_cost, services_cost, total_cost, cancellation_fee, room_id, member_id) VALUES (4, TIMESTAMP(CURDATE() - INTERVAL 3 DAY, '09:00:00'), TIMESTAMP(CURDATE() - INTERVAL 3 DAY, '10:00:00'), 1, 'CANCELLED', 0.00, 0.00, 0.00, 0.00, 3, 5);
INSERT INTO bookings (id, start_time, end_time, attendees, status, room_cost, services_cost, total_cost, cancellation_fee, room_id, member_id) VALUES (5, TIMESTAMP(CURDATE() - INTERVAL 2 DAY, '15:00:00'), TIMESTAMP(CURDATE() - INTERVAL 2 DAY, '17:00:00'), 4, 'CANCELLED', 76500.00, 0.00, 76500.00, 38250.00, 5, 2);
INSERT INTO bookings (id, start_time, end_time, attendees, status, room_cost, services_cost, total_cost, cancellation_fee, room_id, member_id) VALUES (6, TIMESTAMP(CURDATE() - INTERVAL 1 DAY, '08:00:00'), TIMESTAMP(CURDATE() - INTERVAL 1 DAY, '09:00:00'), 1, 'COMPLETED', 0.00, 0.00, 0.00, 0.00, 3, 1);
-- Futuras
INSERT INTO bookings (id, start_time, end_time, attendees, status, room_cost, services_cost, total_cost, cancellation_fee, room_id, member_id) VALUES (7, TIMESTAMP(CURDATE() + INTERVAL 1 DAY, '09:00:00'), TIMESTAMP(CURDATE() + INTERVAL 1 DAY, '11:00:00'), 5, 'CONFIRMED', 0.00, 25000.00, 25000.00, 0.00, 1, 1);
INSERT INTO bookings (id, start_time, end_time, attendees, status, room_cost, services_cost, total_cost, cancellation_fee, room_id, member_id) VALUES (8, TIMESTAMP(CURDATE() + INTERVAL 2 DAY, '10:00:00'), TIMESTAMP(CURDATE() + INTERVAL 2 DAY, '12:00:00'), 6, 'PENDING', 0.00, 38000.00, 38000.00, 0.00, 1, 2);
INSERT INTO bookings (id, start_time, end_time, attendees, status, room_cost, services_cost, total_cost, cancellation_fee, room_id, member_id) VALUES (9, TIMESTAMP(CURDATE() + INTERVAL 2 DAY, '14:00:00'), TIMESTAMP(CURDATE() + INTERVAL 2 DAY, '15:00:00'), 2, 'CONFIRMED', 0.00, 0.00, 0.00, 0.00, 2, 3);
INSERT INTO bookings (id, start_time, end_time, attendees, status, room_cost, services_cost, total_cost, cancellation_fee, room_id, member_id) VALUES (10, TIMESTAMP(CURDATE() + INTERVAL 3 DAY, '09:00:00'), TIMESTAMP(CURDATE() + INTERVAL 3 DAY, '13:00:00'), 10, 'PENDING', 0.00, 250000.00, 250000.00, 0.00, 4, 3);
INSERT INTO bookings (id, start_time, end_time, attendees, status, room_cost, services_cost, total_cost, cancellation_fee, room_id, member_id) VALUES (11, TIMESTAMP(CURDATE() + INTERVAL 3 DAY, '15:00:00'), TIMESTAMP(CURDATE() + INTERVAL 3 DAY, '17:00:00'), 4, 'CONFIRMED', 0.00, 0.00, 0.00, 0.00, 5, 5);
INSERT INTO bookings (id, start_time, end_time, attendees, status, room_cost, services_cost, total_cost, cancellation_fee, room_id, member_id) VALUES (12, TIMESTAMP(CURDATE() + INTERVAL 4 DAY, '08:00:00'), TIMESTAMP(CURDATE() + INTERVAL 4 DAY, '10:00:00'), 1, 'PENDING', 0.00, 0.00, 0.00, 0.00, 3, 1);
INSERT INTO bookings (id, start_time, end_time, attendees, status, room_cost, services_cost, total_cost, cancellation_fee, room_id, member_id) VALUES (13, TIMESTAMP(CURDATE() + INTERVAL 5 DAY, '10:00:00'), TIMESTAMP(CURDATE() + INTERVAL 5 DAY, '11:00:00'), 3, 'CANCELLED', 0.00, 0.00, 0.00, 0.00, 1, 2);
INSERT INTO bookings (id, start_time, end_time, attendees, status, room_cost, services_cost, total_cost, cancellation_fee, room_id, member_id) VALUES (14, TIMESTAMP(CURDATE() + INTERVAL 6 DAY, '16:00:00'), TIMESTAMP(CURDATE() + INTERVAL 6 DAY, '18:00:00'), 8, 'CONFIRMED', 0.00, 40000.00, 40000.00, 0.00, 4, 2);
INSERT INTO bookings (id, start_time, end_time, attendees, status, room_cost, services_cost, total_cost, cancellation_fee, room_id, member_id) VALUES (15, TIMESTAMP(CURDATE() + INTERVAL 7 DAY, '11:00:00'), TIMESTAMP(CURDATE() + INTERVAL 7 DAY, '12:00:00'), 3, 'PENDING', 0.00, 0.00, 0.00, 0.00, 2, 5);

-- ---------- DETALLE DE RESERVAS (servicios) ----------
INSERT INTO booking_items (id, quantity, applied_unit_price, booking_id, service_id) VALUES (1, 4, 5000.00, 1, 1);
INSERT INTO booking_items (id, quantity, applied_unit_price, booking_id, service_id) VALUES (2, 8, 25000.00, 2, 2);
INSERT INTO booking_items (id, quantity, applied_unit_price, booking_id, service_id) VALUES (3, 5, 5000.00, 7, 1);
INSERT INTO booking_items (id, quantity, applied_unit_price, booking_id, service_id) VALUES (4, 6, 5000.00, 8, 1);
INSERT INTO booking_items (id, quantity, applied_unit_price, booking_id, service_id) VALUES (5, 1, 8000.00, 8, 3);
INSERT INTO booking_items (id, quantity, applied_unit_price, booking_id, service_id) VALUES (6, 10, 25000.00, 10, 2);
INSERT INTO booking_items (id, quantity, applied_unit_price, booking_id, service_id) VALUES (7, 8, 5000.00, 14, 1);