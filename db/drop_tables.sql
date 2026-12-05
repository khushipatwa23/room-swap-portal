-- =====================================================================
-- drop_tables.sql
-- Wipes the portal's tables so you can start over from create_tables.sql.
-- Children first, so no foreign key gets in the way.
-- =====================================================================

USE esd_room_swap;

DROP TABLE IF EXISTS swap_application;
DROP TABLE IF EXISTS hostel;
DROP TABLE IF EXISTS students;
DROP TABLE IF EXISTS employees;
DROP TABLE IF EXISTS departments;
-- old table names from before we matched the course class diagram
DROP TABLE IF EXISTS swap_requests;
DROP TABLE IF EXISTS wardens;
DROP TABLE IF EXISTS rooms;
