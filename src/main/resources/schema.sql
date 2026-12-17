
-- =====================================================
-- FOOD WASTE MANAGEMENT SYSTEM - DATABASE SCHEMA
-- Database: MySQL
-- Purpose: Stores users, donors, NGOs, food donations
--          and collection requests.
-- =====================================================

-- Stores login credentials and common user profile details.
-- Each email address must be unique.
CREATE TABLE IF NOT EXISTS users (
    id BIGINT NOT NULL AUTO_INCREMENT,
    name VARCHAR(150) NOT NULL,
    email VARCHAR(180) NOT NULL,
    password VARCHAR(255) NOT NULL,
    user_role VARCHAR(20) NOT NULL,
    phone VARCHAR(40) NOT NULL,
    address VARCHAR(500) NOT NULL,
    PRIMARY KEY (id),
    UNIQUE KEY uk_users_email (email)
);

-- Stores donor information.
-- A donor can optionally be linked to a registered user.
CREATE TABLE IF NOT EXISTS donors (
    id BIGINT NOT NULL AUTO_INCREMENT,
    user_id BIGINT NULL,
    name VARCHAR(150) NOT NULL,
    organization_type VARCHAR(30) NOT NULL,
    phone VARCHAR(40) NOT NULL,
    email VARCHAR(180) NOT NULL,
    address VARCHAR(500) NOT NULL,
    PRIMARY KEY (id),
    UNIQUE KEY uk_donors_email (email),
    UNIQUE KEY uk_donors_user_id (user_id),
    CONSTRAINT fk_donors_user FOREIGN KEY (user_id) REFERENCES users (id)
);

-- Stores NGO details and their optional registered user link.
CREATE TABLE IF NOT EXISTS ngos (
    id BIGINT NOT NULL AUTO_INCREMENT,
    user_id BIGINT NULL,
    name VARCHAR(150) NOT NULL,
    contact_person VARCHAR(150) NOT NULL,
    phone VARCHAR(40) NOT NULL,
    email VARCHAR(180) NOT NULL,
    address VARCHAR(500) NOT NULL,
    PRIMARY KEY (id),
    UNIQUE KEY uk_ngos_email (email),
    UNIQUE KEY uk_ngos_user_id (user_id),
    CONSTRAINT fk_ngos_user FOREIGN KEY (user_id) REFERENCES users (id)
);

-- Stores food donations submitted by donors.
-- The composite index supports filtering by status and expiry time.
CREATE TABLE IF NOT EXISTS donations (
    id BIGINT NOT NULL AUTO_INCREMENT,
    donor_id BIGINT NOT NULL,
    food_name VARCHAR(180) NOT NULL,
    food_type VARCHAR(20) NOT NULL,
    quantity_kg DOUBLE NOT NULL,
    pickup_location VARCHAR(500) NOT NULL,
    expiry_time DATETIME NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'AVAILABLE',
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    KEY idx_donations_status_expiry (status, expiry_time),
    CONSTRAINT fk_donations_donor FOREIGN KEY (donor_id) REFERENCES donors (id)
);

-- Tracks NGO requests to collect available food donations.
-- The index supports finding requests for a donation by request status.
CREATE TABLE IF NOT EXISTS collection_requests (
    id BIGINT NOT NULL AUTO_INCREMENT,
    donation_id BIGINT NOT NULL,
    ngo_id BIGINT NOT NULL,
    request_status VARCHAR(20) NOT NULL DEFAULT 'PENDING',
    requested_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    KEY idx_requests_donation_status (donation_id, request_status),
    CONSTRAINT fk_requests_donation FOREIGN KEY (donation_id) REFERENCES donations (id),
    CONSTRAINT fk_requests_ngo FOREIGN KEY (ngo_id) REFERENCES ngos (id)
);

-- =====================================================
-- SAMPLE DATA FOR DEVELOPMENT AND TESTING
-- =====================================================

-- Sample donor records.
INSERT IGNORE INTO donors (id, name, organization_type, phone, email, address) VALUES
    (1, 'Green Garden Cafe', 'RESTAURANT', '555-0101', 'cafe@example.com', '12 Market Street'),
    (2, 'Sunrise Hostel', 'HOSTEL', '555-0102', 'hostel@example.com', '8 College Road');

-- Sample NGO records.
INSERT IGNORE INTO ngos (id, name, contact_person, phone, email, address) VALUES
    (1, 'Community Food Share', 'Avery Patel', '555-0201', 'share@example.org', '20 Hope Avenue'),
    (2, 'Helping Hands', 'Jordan Lee', '555-0202', 'hands@example.org', '5 Garden Lane');

-- Sample food donation records with different expiry times and statuses.
INSERT IGNORE INTO donations
    (id, donor_id, food_name, food_type, quantity_kg, pickup_location, expiry_time, status, created_at) VALUES
    (1, 1, 'Fresh vegetable curry', 'VEG', 8.5, '12 Market Street', DATE_ADD(NOW(), INTERVAL 1 DAY), 'AVAILABLE', NOW()),
    (2, 2, 'Packed rice meals', 'VEG', 12.0, '8 College Road', DATE_ADD(NOW(), INTERVAL 8 HOUR), 'AVAILABLE', NOW()),
    (3, 1, 'Bread and pastries', 'VEG', 4.0, '12 Market Street', DATE_ADD(NOW(), INTERVAL 2 DAY), 'COLLECTED', NOW());
