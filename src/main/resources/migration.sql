-- CoWorkHub: esquema y datos de prueba (MySQL 8).
-- Equivale a lo que crea Hibernate (ddl-auto=create) + import.sql.
-- Uso: mysql -u root -p < src/main/resources/migration.sql

CREATE DATABASE IF NOT EXISTS coworkhub CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
USE coworkhub;

SET FOREIGN_KEY_CHECKS = 0;
DROP TABLE IF EXISTS booking_items;
DROP TABLE IF EXISTS bookings;
DROP TABLE IF EXISTS user_accounts;
DROP TABLE IF EXISTS members;
DROP TABLE IF EXISTS membership_plans;
DROP TABLE IF EXISTS room_equipment;
DROP TABLE IF EXISTS rooms;
DROP TABLE IF EXISTS equipment;
DROP TABLE IF EXISTS additional_services;
DROP TABLE IF EXISTS locations;
SET FOREIGN_KEY_CHECKS = 1;

-- ===== Tablas =====

create table additional_services (
                                     unit_price decimal(10,2) not null,
                                     id bigint not null auto_increment,
                                     name varchar(100) not null,
                                     primary key (id)
) engine=InnoDB;

create table booking_items (
                               applied_unit_price decimal(10,2) not null,
                               quantity integer not null,
                               booking_id bigint not null,
                               id bigint not null auto_increment,
                               service_id bigint not null,
                               primary key (id)
) engine=InnoDB;

create table bookings (
                          attendees integer not null,
                          cancellation_fee decimal(12,2) not null,
                          room_cost decimal(12,2) not null,
                          services_cost decimal(12,2) not null,
                          total_cost decimal(12,2) not null,
                          end_time datetime(6) not null,
                          id bigint not null auto_increment,
                          member_id bigint not null,
                          room_id bigint not null,
                          start_time datetime(6) not null,
                          status enum ('CANCELLED','COMPLETED','CONFIRMED','PENDING') not null,
                          primary key (id)
) engine=InnoDB;

create table equipment (
                           id bigint not null auto_increment,
                           name varchar(100) not null,
                           primary key (id)
) engine=InnoDB;

create table locations (
                           closing_time time(0) not null,
                           opening_time time(0) not null,
                           id bigint not null auto_increment,
                           city varchar(100) not null,
                           name varchar(100) not null,
                           address varchar(200) not null,
                           primary key (id)
) engine=InnoDB;

create table members (
                         id bigint not null auto_increment,
                         plan_id bigint not null,
                         document_number varchar(30) not null,
                         email varchar(150) not null,
                         full_name varchar(150) not null,
                         status enum ('ACTIVE','SUSPENDED') not null,
                         primary key (id)
) engine=InnoDB;

create table membership_plans (
                                  included_hours_per_month integer not null,
                                  max_active_bookings integer not null,
                                  overage_discount decimal(5,2) not null,
                                  id bigint not null auto_increment,
                                  name varchar(100) not null,
                                  primary key (id)
) engine=InnoDB;

create table room_equipment (
                                equipment_id bigint not null,
                                room_id bigint not null,
                                primary key (equipment_id, room_id)
) engine=InnoDB;

create table rooms (
                       active bit not null,
                       capacity integer not null,
                       hourly_rate decimal(10,2) not null,
                       id bigint not null auto_increment,
                       location_id bigint not null,
                       name varchar(100) not null,
                       type enum ('DESK','MEETING_ROOM','PRIVATE_OFFICE') not null,
                       primary key (id)
) engine=InnoDB;

create table user_accounts (
                               id bigint not null auto_increment,
                               member_id bigint,
                               username varchar(50) not null,
                               password varchar(100) not null,
                               role enum ('ADMIN','MEMBER','RECEPTIONIST') not null,
                               primary key (id)
) engine=InnoDB;


-- ===== Restricciones e índices =====
alter table additional_services add constraint UKf7cdh07s4bs1qavhcdtiftbv4 unique (name);
alter table booking_items add constraint uk_item_booking_service unique (booking_id, service_id);
create index idx_booking_room_time on bookings (room_id, start_time, end_time);
alter table equipment add constraint UKm6whtgwe6ya84f59coio1j1wh unique (name);
alter table members add constraint UKd5c97lgxv17hn0p5c4ttbxxqk unique (document_number);
alter table members add constraint UK9d30a9u1qpg8eou0otgkwrp5d unique (email);
alter table membership_plans add constraint UKnconflq2x1uvxvs7sc0mnmh4 unique (name);
alter table rooms add constraint uk_room_location_name unique (location_id, name);
alter table user_accounts add constraint UKr3au8txwg06sajwqs7ccpmk6j unique (member_id);
alter table user_accounts add constraint UKlxwlgwuy2yrbye2vgs9w9x7mr unique (username);
alter table booking_items add constraint FKrw74irmyat5c39cnjkn02u99m foreign key (booking_id) references bookings (id);
alter table booking_items add constraint FKq2m1rsv5kb7464rmpliamu490 foreign key (service_id) references additional_services (id);
alter table bookings add constraint FK2hu43b2w26um1gql30wbf0173 foreign key (member_id) references members (id);
alter table bookings add constraint FKrgoycol97o21kpjodw1qox4nc foreign key (room_id) references rooms (id);
alter table members add constraint FKjuwy40aicmdogitnkjj38s78k foreign key (plan_id) references membership_plans (id);
alter table room_equipment add constraint FKrmdm2ihfq0rjieivqjmnty6hq foreign key (equipment_id) references equipment (id);
alter table room_equipment add constraint FKiyhaivc7it7c8go6ursatnvte foreign key (room_id) references rooms (id);
alter table rooms add constraint FKn44nnd0bt5f0gwkdtw5ub1esg foreign key (location_id) references locations (id);
alter table user_accounts add constraint FKi5xgh0k33trcuvdqc0dhokec foreign key (member_id) references members (id);

-- ===== Datos de prueba (contraseñas en BCrypt: admin123, recepcion123, ana123, luis123) =====
INSERT INTO locations (id, name, city, address, opening_time, closing_time) VALUES (1, 'Sede Centro', 'Bogotá', 'Calle 19 # 5-30', '07:00:00', '21:00:00');
INSERT INTO locations (id, name, city, address, opening_time, closing_time) VALUES (2, 'Sede Norte', 'Bogotá', 'Carrera 15 # 93-60', '08:00:00', '20:00:00');
INSERT INTO equipment (id, name) VALUES (1, 'Proyector');
INSERT INTO equipment (id, name) VALUES (2, 'Pizarra');
INSERT INTO equipment (id, name) VALUES (3, 'Televisor 55 pulgadas');
INSERT INTO equipment (id, name) VALUES (4, 'Kit de videoconferencia');
INSERT INTO rooms (id, name, type, capacity, hourly_rate, active, location_id) VALUES (1, 'Sala Andes', 'MEETING_ROOM', 8, 50000.00, true, 1);
INSERT INTO rooms (id, name, type, capacity, hourly_rate, active, location_id) VALUES (2, 'Oficina Caribe', 'PRIVATE_OFFICE', 4, 40000.00, true, 1);
INSERT INTO rooms (id, name, type, capacity, hourly_rate, active, location_id) VALUES (3, 'Escritorio Flex A', 'DESK', 1, 10000.00, true, 1);
INSERT INTO rooms (id, name, type, capacity, hourly_rate, active, location_id) VALUES (4, 'Sala Pacífico', 'MEETING_ROOM', 12, 70000.00, true, 2);
INSERT INTO rooms (id, name, type, capacity, hourly_rate, active, location_id) VALUES (5, 'Oficina Amazonas', 'PRIVATE_OFFICE', 6, 45000.00, true, 2);
INSERT INTO rooms (id, name, type, capacity, hourly_rate, active, location_id) VALUES (6, 'Sala Orinoco', 'MEETING_ROOM', 10, 60000.00, false, 2);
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
INSERT INTO additional_services (id, name, unit_price) VALUES (1, 'Café', 5000.00);
INSERT INTO additional_services (id, name, unit_price) VALUES (2, 'Almuerzo', 25000.00);
INSERT INTO additional_services (id, name, unit_price) VALUES (3, 'Paquete de impresiones', 8000.00);
INSERT INTO membership_plans (id, name, included_hours_per_month, overage_discount, max_active_bookings) VALUES (1, 'Básico', 10, 0.00, 2);
INSERT INTO membership_plans (id, name, included_hours_per_month, overage_discount, max_active_bookings) VALUES (2, 'Profesional', 30, 15.00, 5);
INSERT INTO membership_plans (id, name, included_hours_per_month, overage_discount, max_active_bookings) VALUES (3, 'Empresarial', 80, 25.00, 10);
INSERT INTO members (id, document_number, full_name, email, status, plan_id) VALUES (1, '1012345678', 'Ana Gómez', 'ana.gomez@correo.com', 'ACTIVE', 1);
INSERT INTO members (id, document_number, full_name, email, status, plan_id) VALUES (2, '1023456789', 'Luis Pérez', 'luis.perez@correo.com', 'ACTIVE', 2);
INSERT INTO members (id, document_number, full_name, email, status, plan_id) VALUES (3, '1034567890', 'María Rodríguez', 'maria.rodriguez@correo.com', 'ACTIVE', 3);
INSERT INTO members (id, document_number, full_name, email, status, plan_id) VALUES (4, '1045678901', 'Carlos Díaz', 'carlos.diaz@correo.com', 'SUSPENDED', 1);
INSERT INTO members (id, document_number, full_name, email, status, plan_id) VALUES (5, '1056789012', 'Sofía Martínez', 'sofia.martinez@correo.com', 'ACTIVE', 2);
INSERT INTO user_accounts (id, username, password, role, member_id) VALUES (1, 'admin', '$2a$10$21/PiFWPcpstZUlM5D2m0eYAlSv9djN8JSJ6NrCCKLVA5MYiQPOnC', 'ADMIN', NULL);
INSERT INTO user_accounts (id, username, password, role, member_id) VALUES (2, 'recepcion', '$2a$10$utHc9TpxZBYx0FbwGnARZ.5GQQ6nmpuSQmSjr5xioKzYB6190Bryq', 'RECEPTIONIST', NULL);
INSERT INTO user_accounts (id, username, password, role, member_id) VALUES (3, 'ana', '$2a$10$lre3aprpNQFcAf1vsJkYBeRBKapwYKyChIauiFWjph10T5FOZJ1py', 'MEMBER', 1);
INSERT INTO user_accounts (id, username, password, role, member_id) VALUES (4, 'luis', '$2a$10$iKnT74Jv9yQfEsnOTlIc3.NFkUkfYm1TDIxyVkLEuoVpOtRBgyXOy', 'MEMBER', 2);
INSERT INTO bookings (id, start_time, end_time, attendees, status, room_cost, services_cost, total_cost, cancellation_fee, room_id, member_id) VALUES (1, TIMESTAMP(CURDATE() - INTERVAL 10 DAY, '09:00:00'), TIMESTAMP(CURDATE() - INTERVAL 10 DAY, '11:00:00'), 4, 'COMPLETED', 0.00, 20000.00, 20000.00, 0.00, 1, 1);
INSERT INTO bookings (id, start_time, end_time, attendees, status, room_cost, services_cost, total_cost, cancellation_fee, room_id, member_id) VALUES (2, TIMESTAMP(CURDATE() - INTERVAL 7 DAY, '14:00:00'), TIMESTAMP(CURDATE() - INTERVAL 7 DAY, '16:00:00'), 8, 'COMPLETED', 0.00, 200000.00, 200000.00, 0.00, 4, 2);
INSERT INTO bookings (id, start_time, end_time, attendees, status, room_cost, services_cost, total_cost, cancellation_fee, room_id, member_id) VALUES (3, TIMESTAMP(CURDATE() - INTERVAL 5 DAY, '10:00:00'), TIMESTAMP(CURDATE() - INTERVAL 5 DAY, '12:00:00'), 3, 'COMPLETED', 0.00, 0.00, 0.00, 0.00, 2, 3);
INSERT INTO bookings (id, start_time, end_time, attendees, status, room_cost, services_cost, total_cost, cancellation_fee, room_id, member_id) VALUES (4, TIMESTAMP(CURDATE() - INTERVAL 3 DAY, '09:00:00'), TIMESTAMP(CURDATE() - INTERVAL 3 DAY, '10:00:00'), 1, 'CANCELLED', 0.00, 0.00, 0.00, 0.00, 3, 5);
INSERT INTO bookings (id, start_time, end_time, attendees, status, room_cost, services_cost, total_cost, cancellation_fee, room_id, member_id) VALUES (5, TIMESTAMP(CURDATE() - INTERVAL 2 DAY, '15:00:00'), TIMESTAMP(CURDATE() - INTERVAL 2 DAY, '17:00:00'), 4, 'CANCELLED', 76500.00, 0.00, 76500.00, 38250.00, 5, 2);
INSERT INTO bookings (id, start_time, end_time, attendees, status, room_cost, services_cost, total_cost, cancellation_fee, room_id, member_id) VALUES (6, TIMESTAMP(CURDATE() - INTERVAL 1 DAY, '08:00:00'), TIMESTAMP(CURDATE() - INTERVAL 1 DAY, '09:00:00'), 1, 'COMPLETED', 0.00, 0.00, 0.00, 0.00, 3, 1);
INSERT INTO bookings (id, start_time, end_time, attendees, status, room_cost, services_cost, total_cost, cancellation_fee, room_id, member_id) VALUES (7, TIMESTAMP(CURDATE() + INTERVAL 1 DAY, '09:00:00'), TIMESTAMP(CURDATE() + INTERVAL 1 DAY, '11:00:00'), 5, 'CONFIRMED', 0.00, 25000.00, 25000.00, 0.00, 1, 1);
INSERT INTO bookings (id, start_time, end_time, attendees, status, room_cost, services_cost, total_cost, cancellation_fee, room_id, member_id) VALUES (8, TIMESTAMP(CURDATE() + INTERVAL 2 DAY, '10:00:00'), TIMESTAMP(CURDATE() + INTERVAL 2 DAY, '12:00:00'), 6, 'PENDING', 0.00, 38000.00, 38000.00, 0.00, 1, 2);
INSERT INTO bookings (id, start_time, end_time, attendees, status, room_cost, services_cost, total_cost, cancellation_fee, room_id, member_id) VALUES (9, TIMESTAMP(CURDATE() + INTERVAL 2 DAY, '14:00:00'), TIMESTAMP(CURDATE() + INTERVAL 2 DAY, '15:00:00'), 2, 'CONFIRMED', 0.00, 0.00, 0.00, 0.00, 2, 3);
INSERT INTO bookings (id, start_time, end_time, attendees, status, room_cost, services_cost, total_cost, cancellation_fee, room_id, member_id) VALUES (10, TIMESTAMP(CURDATE() + INTERVAL 3 DAY, '09:00:00'), TIMESTAMP(CURDATE() + INTERVAL 3 DAY, '13:00:00'), 10, 'PENDING', 0.00, 250000.00, 250000.00, 0.00, 4, 3);
INSERT INTO bookings (id, start_time, end_time, attendees, status, room_cost, services_cost, total_cost, cancellation_fee, room_id, member_id) VALUES (11, TIMESTAMP(CURDATE() + INTERVAL 3 DAY, '15:00:00'), TIMESTAMP(CURDATE() + INTERVAL 3 DAY, '17:00:00'), 4, 'CONFIRMED', 0.00, 0.00, 0.00, 0.00, 5, 5);
INSERT INTO bookings (id, start_time, end_time, attendees, status, room_cost, services_cost, total_cost, cancellation_fee, room_id, member_id) VALUES (12, TIMESTAMP(CURDATE() + INTERVAL 4 DAY, '08:00:00'), TIMESTAMP(CURDATE() + INTERVAL 4 DAY, '10:00:00'), 1, 'PENDING', 0.00, 0.00, 0.00, 0.00, 3, 1);
INSERT INTO bookings (id, start_time, end_time, attendees, status, room_cost, services_cost, total_cost, cancellation_fee, room_id, member_id) VALUES (13, TIMESTAMP(CURDATE() + INTERVAL 5 DAY, '10:00:00'), TIMESTAMP(CURDATE() + INTERVAL 5 DAY, '11:00:00'), 3, 'CANCELLED', 0.00, 0.00, 0.00, 0.00, 1, 2);
INSERT INTO bookings (id, start_time, end_time, attendees, status, room_cost, services_cost, total_cost, cancellation_fee, room_id, member_id) VALUES (14, TIMESTAMP(CURDATE() + INTERVAL 6 DAY, '16:00:00'), TIMESTAMP(CURDATE() + INTERVAL 6 DAY, '18:00:00'), 8, 'CONFIRMED', 0.00, 40000.00, 40000.00, 0.00, 4, 2);
INSERT INTO bookings (id, start_time, end_time, attendees, status, room_cost, services_cost, total_cost, cancellation_fee, room_id, member_id) VALUES (15, TIMESTAMP(CURDATE() + INTERVAL 7 DAY, '11:00:00'), TIMESTAMP(CURDATE() + INTERVAL 7 DAY, '12:00:00'), 3, 'PENDING', 0.00, 0.00, 0.00, 0.00, 2, 5);
INSERT INTO booking_items (id, quantity, applied_unit_price, booking_id, service_id) VALUES (1, 4, 5000.00, 1, 1);
INSERT INTO booking_items (id, quantity, applied_unit_price, booking_id, service_id) VALUES (2, 8, 25000.00, 2, 2);
INSERT INTO booking_items (id, quantity, applied_unit_price, booking_id, service_id) VALUES (3, 5, 5000.00, 7, 1);
INSERT INTO booking_items (id, quantity, applied_unit_price, booking_id, service_id) VALUES (4, 6, 5000.00, 8, 1);
INSERT INTO booking_items (id, quantity, applied_unit_price, booking_id, service_id) VALUES (5, 1, 8000.00, 8, 3);
INSERT INTO booking_items (id, quantity, applied_unit_price, booking_id, service_id) VALUES (6, 10, 25000.00, 10, 2);
INSERT INTO booking_items (id, quantity, applied_unit_price, booking_id, service_id) VALUES (7, 8, 5000.00, 14, 1);