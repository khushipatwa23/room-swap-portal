-- =====================================================================
-- alter_tables.sql
-- Step 2 of 3. Adds every relationship and rule on top of the bare tables:
-- unique keys, foreign keys, check constraints and lookup indexes.
-- Run after create_tables.sql, once.
-- =====================================================================

USE esd_room_swap;

-- ---------- departments ----------
ALTER TABLE departments
    ADD CONSTRAINT uk_departments_name UNIQUE (name);

-- ---------- employees ----------
-- email is how Google login finds the employee, so it has to be unique
ALTER TABLE employees
    ADD CONSTRAINT uk_employees_email UNIQUE (email),
    ADD CONSTRAINT fk_employees_department FOREIGN KEY (department)
        REFERENCES departments (department_id) ON UPDATE CASCADE ON DELETE SET NULL;

-- ---------- students ----------
ALTER TABLE students
    ADD CONSTRAINT uk_students_roll_number UNIQUE (roll_number),
    ADD CONSTRAINT uk_students_email UNIQUE (email),
    ADD CONSTRAINT ck_students_cgpa CHECK (cgpa IS NULL OR (cgpa >= 0 AND cgpa <= 4));

-- ---------- hostel ----------
-- student_id is UNIQUE: a student can hold at most one room, so a swap can never
-- leave someone in two rooms (or two people in one row).
-- If a student is deleted the room just becomes vacant.
ALTER TABLE hostel
    ADD CONSTRAINT uk_hostel_name_room UNIQUE (name, room_number),
    ADD CONSTRAINT uk_hostel_student UNIQUE (student_id),
    ADD CONSTRAINT ck_hostel_floor CHECK (floor >= 0),
    ADD CONSTRAINT fk_hostel_student FOREIGN KEY (student_id)
        REFERENCES students (student_id) ON UPDATE CASCADE ON DELETE SET NULL;

-- ---------- swap_application ----------
-- RESTRICT: a student or room that shows up in swap history can't be deleted (or have its
-- id changed) by accident and leave the history pointing at nothing. MySQL also needs
-- RESTRICT here to allow the CHECK on applicant / recipient below.
ALTER TABLE swap_application
    ADD CONSTRAINT fk_swap_applicant FOREIGN KEY (applicant)
        REFERENCES students (student_id) ON UPDATE RESTRICT ON DELETE RESTRICT,
    ADD CONSTRAINT fk_swap_recipient FOREIGN KEY (recipient)
        REFERENCES students (student_id) ON UPDATE RESTRICT ON DELETE RESTRICT,
    ADD CONSTRAINT fk_swap_applicant_room FOREIGN KEY (applicant_hostel_id)
        REFERENCES hostel (id) ON UPDATE RESTRICT ON DELETE RESTRICT,
    ADD CONSTRAINT fk_swap_recipient_room FOREIGN KEY (recipient_hostel_id)
        REFERENCES hostel (id) ON UPDATE RESTRICT ON DELETE RESTRICT,
    ADD CONSTRAINT ck_swap_status CHECK (status IN ('PENDING', 'ACCEPTED', 'REJECTED', 'CANCELLED')),
    ADD CONSTRAINT ck_swap_not_self CHECK (applicant <> recipient);

-- the dashboard asks "pending applications sent to me" on every load, and the cascade asks
-- "pending applications involving these two students", so index by person + status
CREATE INDEX idx_swap_recipient_status ON swap_application (recipient, status);
CREATE INDEX idx_swap_applicant_status ON swap_application (applicant, status);
