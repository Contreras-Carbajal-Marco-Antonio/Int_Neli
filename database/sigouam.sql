-- =====================================================================
--  SIGOUAM - Base de datos
--  Una sola tabla: roles. Cada rol tiene su contraseña y con ella se
--  inicia sesión en el sistema (login por rol).
--  Compatible con MySQL 8 y MariaDB (XAMPP).
--
--  Ejecutar:  mysql -u root -p < database/sigouam.sql
--  (o pegarlo en phpMyAdmin > pestaña SQL)
--
--  Contraseñas de DESARROLLO (solo para tu PC; en producción se cambian):
--    doctor        -> Doctor2026!
--    farmacia      -> Farmacia2026!
--    recepcionista -> Recepcion2026!
--
--  Para cambiar una contraseña, genera el hash y actualízalo:
--    java -cp target/classes mx.edu.utez.int_nelida.auth.Contrasenas "NuevaContraseña"
--    UPDATE roles SET contrasena_hash = '<hash>' WHERE nombre = 'doctor';
-- =====================================================================

CREATE DATABASE IF NOT EXISTS sigouam
    CHARACTER SET utf8mb4
    COLLATE utf8mb4_unicode_ci;

USE sigouam;

-- ---------------------------------------------------------------------
--  Tabla: roles
--  Cada rol corresponde a un área del sistema:
--    doctor        -> Triage (llamar paciente), Consultorio médico e Historial
--    farmacia      -> Farmacia (despacho de recetas) y Administración (inventario)
--    recepcionista -> Triage (registro y cola de pacientes)
-- ---------------------------------------------------------------------
DROP TABLE IF EXISTS roles;

CREATE TABLE roles (
    id_rol          INT UNSIGNED  NOT NULL AUTO_INCREMENT,
    nombre          VARCHAR(30)   NOT NULL,
    descripcion     VARCHAR(150)  NOT NULL,
    contrasena_hash VARCHAR(255)  NOT NULL COMMENT 'PBKDF2-SHA256: pbkdf2_sha256$iteraciones$sal$hash',
    activo          TINYINT(1)    NOT NULL DEFAULT 1,
    creado_en       TIMESTAMP     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT pk_roles PRIMARY KEY (id_rol),
    CONSTRAINT uq_roles_nombre UNIQUE (nombre)
) ENGINE = InnoDB;

INSERT INTO roles (nombre, descripcion, contrasena_hash) VALUES
    ('doctor',        'Consultorio médico e historial',
     'pbkdf2_sha256$120000$gaman4OiQvg/dkGT9mZWVg==$MN9AUQDhchjAKD8ZA/EuonhrICpb49VADNP+lmxGN1U='),
    ('farmacia',      'Despacho de recetas e inventario',
     'pbkdf2_sha256$120000$e+vpQRhZDHNvWX7E+UDvzw==$hkcH75es/Q49HPzH4KgrvjRl8QAsd65HkJigY/Yh/2E='),
    ('recepcionista', 'Registro de pacientes en triage',
     'pbkdf2_sha256$120000$uUdDIKi9HN24ER8DQFW6GA==$oWbtaz2zGzFPSuNVyE8g015N0gxfVpolJw/jBKTn/qE=');

SELECT id_rol, nombre, descripcion, activo FROM roles;
