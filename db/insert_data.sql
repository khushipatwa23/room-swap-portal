-- =====================================================================
-- insert_data.sql
-- Step 3 of 3. Demo data: the Estate department, 1 warden (Admin),
-- 4 demo students and their 4 hostel rooms.
--
-- Login is with Google, so an account can only sign in if its email is here.
-- The three real Gmail accounts used in the demo:
--   * warden (Admin)            -> patwakhushi23@gmail.com
--   * Khushi (Normal User)      -> 4407.khushi.stkabirnav@gmail.com
--   * Nitya Shree (Normal User) -> swayampatwa8@gmail.com
-- Priti and Suchi keep placeholder emails; they're there so there's more than one
-- person to pick from, and to show the cascade cancelling their requests.
-- =====================================================================

USE esd_room_swap;

INSERT INTO departments (department_id, name, capacity) VALUES
    (1, 'Estate', 10);

INSERT INTO employees (employee_id, first_name, last_name, email, title, department) VALUES
    (1, 'Hostel', 'Warden', 'patwakhushi23@gmail.com', 'Hostel Warden', 1);   -- Admin login

INSERT INTO students (student_id, roll_number, first_name, last_name, email, graduation_year) VALUES
    (1, 'MT2026043', 'Khushi', NULL,    '4407.khushi.stkabirnav@gmail.com', 2026),   -- Normal User login
    (2, 'MT2026075', 'Priti',  NULL,    'priti@iiitb.ac.in',                2026),
    (3, 'MT2026110', 'Suchi',  NULL,    'suchi@iiitb.ac.in',                2026),
    (4, 'MT2026120', 'Nitya',  'Shree', 'swayampatwa8@gmail.com',           2026);   -- Normal User login

INSERT INTO hostel (id, name, floor, room_number, student_id) VALUES
    (1, 'Block A', 1, '101', 1),
    (2, 'Block A', 1, '102', 2),
    (3, 'Block B', 2, '201', 3),
    (4, 'Block B', 2, '202', 4);
