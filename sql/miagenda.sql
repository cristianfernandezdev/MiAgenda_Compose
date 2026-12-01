-- Importar una vez desde phpMyAdmin o desde el cliente MariaDB de XAMPP.
-- No borra datos existentes ni modifica usuarios del servidor.
CREATE DATABASE IF NOT EXISTS miagenda CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
USE miagenda;
CREATE TABLE IF NOT EXISTS contactos (
    id CHAR(36) NOT NULL PRIMARY KEY,
    nombre VARCHAR(100) NOT NULL,
    telefono CHAR(9) NOT NULL,
    email VARCHAR(254) NULL,
    categoria VARCHAR(30) NOT NULL DEFAULT 'Otros',
    favorito TINYINT(1) NOT NULL DEFAULT 0,
    notas TEXT NULL,
    INDEX idx_contactos_nombre (nombre)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
