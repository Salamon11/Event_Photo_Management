-- ============================================================
-- Event Photo Management - Database Schema (MySQL 8)
-- ============================================================
-- Note: Hibernate (spring.jpa.hibernate.ddl-auto=update) will
-- create/update these tables automatically on application startup.
-- This script is provided for reference, manual provisioning,
-- or CI database setup.
-- ============================================================

CREATE DATABASE IF NOT EXISTS event_photo_db
    CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;

USE event_photo_db;

-- ------------------------------------------------------------
-- Table: events
-- ------------------------------------------------------------
CREATE TABLE IF NOT EXISTS events (
    event_id        CHAR(36)      NOT NULL PRIMARY KEY,
    event_name      VARCHAR(150)  NOT NULL,
    description     VARCHAR(2000),
    event_date      DATE          NOT NULL,
    venue           VARCHAR(255)  NOT NULL,
    organizer_name  VARCHAR(150)  NOT NULL,
    created_by      VARCHAR(255),
    created_at      DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at      DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    INDEX idx_events_event_date (event_date)
) ENGINE=InnoDB;

-- ------------------------------------------------------------
-- Table: users
-- ------------------------------------------------------------
CREATE TABLE IF NOT EXISTS users (
    user_id         CHAR(36)      NOT NULL PRIMARY KEY,
    name            VARCHAR(150)  NOT NULL,
    email           VARCHAR(255)  NOT NULL UNIQUE,
    profile_picture VARCHAR(1000),
    google_id       VARCHAR(100)  UNIQUE,
    role            VARCHAR(20)   NOT NULL DEFAULT 'GUEST',
    created_at      DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP,
    last_login_at   DATETIME,
    CONSTRAINT chk_users_role CHECK (role IN ('ADMIN', 'GUEST'))
) ENGINE=InnoDB;

-- ------------------------------------------------------------
-- Table: event_users  (attendees linked to an event)
-- ------------------------------------------------------------
CREATE TABLE IF NOT EXISTS event_users (
    event_user_id   CHAR(36)   NOT NULL PRIMARY KEY,
    event_id        CHAR(36)   NOT NULL,
    user_id         CHAR(36)   NOT NULL,
    joined_at       DATETIME   NOT NULL DEFAULT CURRENT_TIMESTAMP,
    UNIQUE KEY uq_event_user (event_id, user_id),
    CONSTRAINT fk_event_users_event FOREIGN KEY (event_id) REFERENCES events(event_id) ON DELETE CASCADE,
    CONSTRAINT fk_event_users_user  FOREIGN KEY (user_id)  REFERENCES users(user_id)   ON DELETE CASCADE
) ENGINE=InnoDB;

-- ------------------------------------------------------------
-- Table: qr_tokens
-- ------------------------------------------------------------
CREATE TABLE IF NOT EXISTS qr_tokens (
    qr_id           CHAR(36)      NOT NULL PRIMARY KEY,
    event_id        CHAR(36)      NOT NULL,
    token           VARCHAR(255)  NOT NULL UNIQUE,
    qr_image_path   VARCHAR(500),
    expires_at      DATETIME,
    active          BOOLEAN       NOT NULL DEFAULT TRUE,
    created_at      DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_qr_tokens_event FOREIGN KEY (event_id) REFERENCES events(event_id) ON DELETE CASCADE,
    INDEX idx_qr_tokens_active (event_id, active)
) ENGINE=InnoDB;

-- ------------------------------------------------------------
-- Table: guest_registration
-- ------------------------------------------------------------
CREATE TABLE IF NOT EXISTS guest_registration (
    registration_id CHAR(36)     NOT NULL PRIMARY KEY,
    event_id        CHAR(36)     NOT NULL,
    user_id         CHAR(36)     NOT NULL,
    guest_name      VARCHAR(150) NOT NULL,
    email           VARCHAR(255) NOT NULL,
    profile_picture VARCHAR(1000),
    registered_at   DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    UNIQUE KEY uq_guest_event_user (event_id, user_id),
    CONSTRAINT fk_guest_reg_event FOREIGN KEY (event_id) REFERENCES events(event_id) ON DELETE CASCADE,
    CONSTRAINT fk_guest_reg_user  FOREIGN KEY (user_id)  REFERENCES users(user_id)   ON DELETE CASCADE,
    INDEX idx_guest_reg_event (event_id),
    INDEX idx_guest_reg_user (user_id)
) ENGINE=InnoDB;

-- ------------------------------------------------------------
-- Table: photos
-- ------------------------------------------------------------
CREATE TABLE IF NOT EXISTS photos (
    photo_id           CHAR(36)      NOT NULL PRIMARY KEY,
    event_id           CHAR(36)      NOT NULL,
    file_name          VARCHAR(255)  NOT NULL,
    original_file_name VARCHAR(500)  NOT NULL,
    mime_type          VARCHAR(100)  NOT NULL,
    file_size          BIGINT        NOT NULL,
    storage_path       VARCHAR(1000) NOT NULL,
    thumbnail_path     VARCHAR(1000),
    caption            VARCHAR(500),
    uploaded_by        VARCHAR(255),
    created_at         DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at         DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT fk_photos_event FOREIGN KEY (event_id) REFERENCES events(event_id) ON DELETE CASCADE,
    INDEX idx_photos_event_id (event_id),
    INDEX idx_photos_created_at (created_at)
) ENGINE=InnoDB;

-- ------------------------------------------------------------
-- Table: photo_guest_mapping
-- ------------------------------------------------------------
CREATE TABLE IF NOT EXISTS photo_guest_mapping (
    mapping_id CHAR(36)     NOT NULL PRIMARY KEY,
    photo_id   CHAR(36)     NOT NULL,
    user_id    CHAR(36)     NOT NULL,
    tagged_by  VARCHAR(255),
    tagged_at  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    UNIQUE KEY uq_photo_guest (photo_id, user_id),
    CONSTRAINT fk_mapping_photo FOREIGN KEY (photo_id) REFERENCES photos(photo_id) ON DELETE CASCADE,
    CONSTRAINT fk_mapping_user  FOREIGN KEY (user_id)  REFERENCES users(user_id)   ON DELETE CASCADE,
    INDEX idx_mapping_photo (photo_id),
    INDEX idx_mapping_user (user_id)
) ENGINE=InnoDB;
