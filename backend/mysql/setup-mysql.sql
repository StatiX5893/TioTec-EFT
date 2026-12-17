-- Ejecutar con una cuenta administradora de MySQL en el equipo de desarrollo.
CREATE DATABASE IF NOT EXISTS tiotec_evaluaciones DEFAULT CHARACTER SET utf8mb4;
CREATE DATABASE IF NOT EXISTS tiotec_plan DEFAULT CHARACTER SET utf8mb4;

CREATE USER IF NOT EXISTS 'tiotec_app'@'localhost' IDENTIFIED BY RANDOM PASSWORD;
GRANT ALL PRIVILEGES ON tiotec_evaluaciones.* TO 'tiotec_app'@'localhost';
GRANT ALL PRIVILEGES ON tiotec_plan.* TO 'tiotec_app'@'localhost';
