-- ChargeQueue MySQL 8.x Normalized Database Schema
-- Database: chargequeue

CREATE DATABASE IF NOT EXISTS chargequeue
  CHARACTER SET utf8mb4
  COLLATE utf8mb4_unicode_ci;

USE chargequeue;

-- 1. Roles
CREATE TABLE IF NOT EXISTS roles (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    name VARCHAR(30) NOT NULL UNIQUE
) ENGINE=InnoDB;

-- 2. Users
CREATE TABLE IF NOT EXISTS users (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    full_name VARCHAR(120) NOT NULL,
    email VARCHAR(160) NOT NULL UNIQUE,
    mobile_number VARCHAR(20) NOT NULL,
    password_hash VARCHAR(255) NOT NULL,
    role_id BIGINT NOT NULL,
    enabled BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT fk_users_role FOREIGN KEY (role_id) REFERENCES roles(id),
    INDEX idx_users_email (email)
) ENGINE=InnoDB;

-- 3. Vehicles
CREATE TABLE IF NOT EXISTS vehicles (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT NOT NULL,
    registration_number VARCHAR(30) NOT NULL UNIQUE,
    manufacturer VARCHAR(80) NOT NULL,
    model VARCHAR(80) NOT NULL,
    vehicle_category VARCHAR(30) NOT NULL,
    battery_capacity_kwh DECIMAL(6,2) NOT NULL,
    current_battery_pct DECIMAL(5,2) NOT NULL,
    desired_battery_pct DECIMAL(5,2) NOT NULL,
    supported_connector_type VARCHAR(30) NOT NULL,
    max_ac_power_kw DECIMAL(6,2) NOT NULL,
    max_dc_power_kw DECIMAL(6,2) NOT NULL,
    efficiency_kwh_per_100km DECIMAL(5,2) NOT NULL DEFAULT 15.00,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT fk_vehicles_user FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE,
    INDEX idx_vehicles_user (user_id)
) ENGINE=InnoDB;

-- 4. Charging Stations
CREATE TABLE IF NOT EXISTS charging_stations (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    name VARCHAR(160) NOT NULL,
    operator_name VARCHAR(120) NOT NULL,
    address VARCHAR(255) NOT NULL,
    city VARCHAR(80) NOT NULL,
    district VARCHAR(80) NOT NULL,
    state VARCHAR(80) NOT NULL DEFAULT 'Tamil Nadu',
    postal_code VARCHAR(15) NOT NULL,
    latitude DOUBLE NOT NULL,
    longitude DOUBLE NOT NULL,
    contact_info VARCHAR(100),
    operating_hours VARCHAR(80) NOT NULL DEFAULT '24x7',
    status VARCHAR(30) NOT NULL DEFAULT 'OPEN',
    facilities VARCHAR(255),
    base_price_per_kwh DECIMAL(7,2) NOT NULL,
    is_sample_data BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    INDEX idx_stations_city (city),
    INDEX idx_stations_state (state),
    INDEX idx_stations_coords (latitude, longitude),
    INDEX idx_stations_status (status)
) ENGINE=InnoDB;

-- 5. Chargers (Ports)
CREATE TABLE IF NOT EXISTS chargers (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    station_id BIGINT NOT NULL,
    charger_code VARCHAR(40) NOT NULL,
    connector_type VARCHAR(30) NOT NULL,
    charger_type VARCHAR(10) NOT NULL,
    power_rating_kw DECIMAL(6,2) NOT NULL,
    status VARCHAR(30) NOT NULL DEFAULT 'AVAILABLE',
    price_per_kwh DECIMAL(7,2) NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT fk_chargers_station FOREIGN KEY (station_id) REFERENCES charging_stations(id) ON DELETE CASCADE,
    UNIQUE KEY uk_station_charger_code (station_id, charger_code),
    INDEX idx_chargers_station_status (station_id, status),
    INDEX idx_chargers_connector (connector_type)
) ENGINE=InnoDB;

-- 6. Bookings
CREATE TABLE IF NOT EXISTS bookings (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    booking_reference VARCHAR(40) NOT NULL UNIQUE,
    user_id BIGINT NOT NULL,
    vehicle_id BIGINT NOT NULL,
    station_id BIGINT NOT NULL,
    charger_id BIGINT NOT NULL,
    start_time DATETIME NOT NULL,
    end_time DATETIME NOT NULL,
    estimated_duration_minutes INT NOT NULL,
    estimated_energy_kwh DECIMAL(7,2) NOT NULL,
    estimated_cost DECIMAL(9,2) NOT NULL,
    status VARCHAR(30) NOT NULL DEFAULT 'CONFIRMED',
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT fk_bookings_user FOREIGN KEY (user_id) REFERENCES users(id),
    CONSTRAINT fk_bookings_vehicle FOREIGN KEY (vehicle_id) REFERENCES vehicles(id),
    CONSTRAINT fk_bookings_station FOREIGN KEY (station_id) REFERENCES charging_stations(id),
    CONSTRAINT fk_bookings_charger FOREIGN KEY (charger_id) REFERENCES chargers(id),
    INDEX idx_bookings_charger_window (charger_id, status, start_time, end_time),
    INDEX idx_bookings_user (user_id, status)
) ENGINE=InnoDB;

-- 7. Queue Entries
CREATE TABLE IF NOT EXISTS queue_entries (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT NOT NULL,
    vehicle_id BIGINT NOT NULL,
    station_id BIGINT NOT NULL,
    preferred_connector_type VARCHAR(30) NOT NULL,
    battery_urgency_pct DECIMAL(5,2) NOT NULL,
    desired_battery_pct DECIMAL(5,2) NOT NULL,
    required_energy_kwh DECIMAL(7,2) NOT NULL,
    priority_score DOUBLE NOT NULL DEFAULT 0.0,
    queue_position INT NOT NULL DEFAULT 0,
    estimated_wait_minutes INT NOT NULL DEFAULT 0,
    status VARCHAR(30) NOT NULL DEFAULT 'WAITING',
    allocated_charger_id BIGINT NULL,
    joined_at DATETIME NOT NULL,
    allocated_at DATETIME NULL,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT fk_queue_user FOREIGN KEY (user_id) REFERENCES users(id),
    CONSTRAINT fk_queue_vehicle FOREIGN KEY (vehicle_id) REFERENCES vehicles(id),
    CONSTRAINT fk_queue_station FOREIGN KEY (station_id) REFERENCES charging_stations(id),
    CONSTRAINT fk_queue_charger FOREIGN KEY (allocated_charger_id) REFERENCES chargers(id),
    INDEX idx_queue_station_status (station_id, status, priority_score DESC)
) ENGINE=InnoDB;

-- 8. Charging Sessions
CREATE TABLE IF NOT EXISTS charging_sessions (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    booking_id BIGINT NULL,
    queue_entry_id BIGINT NULL,
    user_id BIGINT NOT NULL,
    vehicle_id BIGINT NOT NULL,
    station_id BIGINT NOT NULL,
    charger_id BIGINT NOT NULL,
    start_time DATETIME NOT NULL,
    estimated_end_time DATETIME NOT NULL,
    actual_end_time DATETIME NULL,
    initial_battery_pct DECIMAL(5,2) NOT NULL,
    target_battery_pct DECIMAL(5,2) NOT NULL,
    energy_delivered_kwh DECIMAL(7,2) NOT NULL DEFAULT 0.00,
    total_cost DECIMAL(9,2) NOT NULL DEFAULT 0.00,
    status VARCHAR(30) NOT NULL DEFAULT 'IN_PROGRESS',
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT fk_sessions_booking FOREIGN KEY (booking_id) REFERENCES bookings(id),
    CONSTRAINT fk_sessions_queue FOREIGN KEY (queue_entry_id) REFERENCES queue_entries(id),
    CONSTRAINT fk_sessions_user FOREIGN KEY (user_id) REFERENCES users(id),
    CONSTRAINT fk_sessions_vehicle FOREIGN KEY (vehicle_id) REFERENCES vehicles(id),
    CONSTRAINT fk_sessions_station FOREIGN KEY (station_id) REFERENCES charging_stations(id),
    CONSTRAINT fk_sessions_charger FOREIGN KEY (charger_id) REFERENCES chargers(id),
    INDEX idx_sessions_user_status (user_id, status),
    INDEX idx_sessions_station_status (station_id, status)
) ENGINE=InnoDB;

-- 9. Station Availability Snapshot
CREATE TABLE IF NOT EXISTS station_availability (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    station_id BIGINT NOT NULL UNIQUE,
    total_chargers INT NOT NULL DEFAULT 0,
    available_chargers INT NOT NULL DEFAULT 0,
    occupied_chargers INT NOT NULL DEFAULT 0,
    reserved_chargers INT NOT NULL DEFAULT 0,
    out_of_service_chargers INT NOT NULL DEFAULT 0,
    active_queue_count INT NOT NULL DEFAULT 0,
    estimated_wait_minutes INT NOT NULL DEFAULT 0,
    last_updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT fk_availability_station FOREIGN KEY (station_id) REFERENCES charging_stations(id) ON DELETE CASCADE
) ENGINE=InnoDB;

-- 10. Notifications
CREATE TABLE IF NOT EXISTS notifications (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT NOT NULL,
    title VARCHAR(140) NOT NULL,
    message VARCHAR(500) NOT NULL,
    type VARCHAR(40) NOT NULL,
    is_read BOOLEAN NOT NULL DEFAULT FALSE,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_notifications_user FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE,
    INDEX idx_notifications_user (user_id, is_read, created_at DESC)
) ENGINE=InnoDB;
