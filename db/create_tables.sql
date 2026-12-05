-- =====================================================================
-- create_tables.sql
-- Student Room Swapping Portal (Academic ERP, use case 7.2)
--
-- Step 1 of 3. Creates the database and the five tables we use from the
-- Academic-ERP class diagram, with primary keys and NOT NULL columns only.
-- Foreign keys, unique keys, checks and indexes come in alter_tables.sql,
-- so the tables can be created in any order.
--
-- Run order: create_tables.sql -> alter_tables.sql -> insert_data.sql
-- =====================================================================

CREATE DATABASE IF NOT EXISTS esd_room_swap
    DEFAULT CHARACTER SET utf8mb4
    DEFAULT COLLATE utf8mb4_unicode_ci;

USE esd_room_swap;

-- Departments. Employees of the "Estate" department run the hostels.
CREATE TABLE IF NOT EXISTS departments (
    department_id  BIGINT        NOT NULL AUTO_INCREMENT,
    name           VARCHAR(255)  NOT NULL,
    capacity       INT,
    CONSTRAINT pk_departments PRIMARY KEY (department_id)
) ENGINE = InnoDB;

-- Employees. An Estate employee (the hostel warden) is the Admin of this portal.
CREATE TABLE IF NOT EXISTS employees (
    employee_id      BIGINT        NOT NULL AUTO_INCREMENT,
    first_name       VARCHAR(255)  NOT NULL,
    last_name        VARCHAR(255),
    email            VARCHAR(255)  NOT NULL,
    title            VARCHAR(255),
    photograph_path  VARCHAR(255),
    department       BIGINT,
    CONSTRAINT pk_employees PRIMARY KEY (employee_id)
) ENGINE = InnoDB;

-- Students (Normal User role). Log in with the Google account in `email`.
-- domain / specialisation / placement_id point at tables owned by other ERP
-- modules, which this project doesn't have, so they're plain nullable ids.
CREATE TABLE IF NOT EXISTS students (
    student_id       BIGINT        NOT NULL AUTO_INCREMENT,
    roll_number      VARCHAR(255)  NOT NULL,
    first_name       VARCHAR(255)  NOT NULL,
    last_name        VARCHAR(255),
    email            VARCHAR(255)  NOT NULL,
    photograph_path  VARCHAR(255),
    cgpa             DECIMAL(4,2),
    total_credits    INT,
    graduation_year  INT,
    domain           BIGINT,
    specialisation   BIGINT,
    placement_id     BIGINT,
    CONSTRAINT pk_students PRIMARY KEY (student_id)
) ENGINE = InnoDB;

-- Hostel rooms. student_id is who lives there (NULL = vacant).
-- A swap exchanges the student_id of two of these rows.
CREATE TABLE IF NOT EXISTS hostel (
    id           BIGINT        NOT NULL AUTO_INCREMENT,
    name         VARCHAR(255)  NOT NULL,
    floor        INT           NOT NULL,
    room_number  VARCHAR(255)  NOT NULL,
    student_id   BIGINT,
    CONSTRAINT pk_hostel PRIMARY KEY (id)
) ENGINE = InnoDB;

-- Swap applications: applicant asks recipient to exchange rooms.
-- applicant_hostel_id / recipient_hostel_id / created_at / responded_at are our
-- additions to the diagram: they record which rooms were involved and when, so
-- history still makes sense after the rooms have changed hands.
CREATE TABLE IF NOT EXISTS swap_application (
    id                   BIGINT        NOT NULL AUTO_INCREMENT,
    applicant            BIGINT        NOT NULL,
    recipient            BIGINT        NOT NULL,
    applicant_message    VARCHAR(500),
    status               VARCHAR(20)   NOT NULL DEFAULT 'PENDING',
    recipient_message    VARCHAR(500),
    applicant_hostel_id  BIGINT        NOT NULL,
    recipient_hostel_id  BIGINT        NOT NULL,
    created_at           DATETIME(6)   NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    responded_at         DATETIME(6),
    CONSTRAINT pk_swap_application PRIMARY KEY (id)
) ENGINE = InnoDB;
