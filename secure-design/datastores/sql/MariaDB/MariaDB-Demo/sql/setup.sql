-- Run as database administrator: sudo mariadb < sql/setup.sql

CREATE DATABASE IF NOT EXISTS testdb;

CREATE USER IF NOT EXISTS 'student'@'localhost' IDENTIFIED BY 'student';

-- Least privilege: only data and schema operations on testdb
GRANT SELECT, INSERT, UPDATE, DELETE, CREATE, DROP, INDEX, ALTER
    ON testdb.* TO 'student'@'localhost';

FLUSH PRIVILEGES;
