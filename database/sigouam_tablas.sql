-- =====================================================================
--  SIGOUAM - Tablas del sistema (pacientes, consultas, recetas, inventario)
--  Se ejecuta DESPUÉS de sigouam.sql, sobre la misma base de datos.
--  No borra nada: usa CREATE TABLE IF NOT EXISTS, así que se puede volver
--  a ejecutar sin perder datos. Compatible con MySQL 8 y MariaDB (XAMPP).
--
--  Ejecutar (con la base ya elegida):
--    mysql -u root -p sigouam < database/sigouam_tablas.sql
--  (o en phpMyAdmin: elegir la base sigouam > pestaña SQL > pegar)
--
--  Cómo se relacionan con las estructuras del código:
--    pacientes (estado = 'espera')          -> ColaPrioridad de triage
--    pacientes (estado = 'en_atencion')     -> paciente en el consultorio
--    consultas (estado = 'borrador')        -> consulta en curso
--    acciones_clinicas del borrador         -> Pila de "deshacer"
--    consultas finalizadas del día          -> Pila del historial
--    recetas (estado = 'pendiente')         -> Cola de farmacia
--    medicamentos (activo = 1), por id      -> Lista del inventario
-- =====================================================================

-- ---------------------------------------------------------------------
--  Inventario de farmacia
-- ---------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS medicamentos (
    id_medicamento  INT UNSIGNED  NOT NULL AUTO_INCREMENT,
    nombre          VARCHAR(120)  NOT NULL,
    categoria       VARCHAR(80)   NOT NULL,
    cantidad        INT UNSIGNED  NOT NULL DEFAULT 0 COMMENT 'Unidades en existencia (nunca negativas)',
    caducidad       DATE          NOT NULL,
    activo          TINYINT(1)    NOT NULL DEFAULT 1 COMMENT '0 = eliminado del inventario (se conserva por las recetas viejas)',
    creado_en       TIMESTAMP     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT pk_medicamentos PRIMARY KEY (id_medicamento),
    INDEX ix_medicamentos_activo (activo, id_medicamento)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci;

-- ---------------------------------------------------------------------
--  Pacientes de triage
-- ---------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS pacientes (
    id_paciente     INT UNSIGNED  NOT NULL AUTO_INCREMENT,
    nombre_o_curp   VARCHAR(120)  NOT NULL,
    edad            TINYINT UNSIGNED NOT NULL,
    genero          VARCHAR(20)   NOT NULL,
    motivo          TEXT          NOT NULL,
    prioridad       TINYINT       NOT NULL COMMENT '1 = Alta, 2 = Media, 3 = Baja',
    alergias        VARCHAR(255)  NOT NULL DEFAULT 'No referidas',
    consultorio     VARCHAR(50)   NULL,
    estado          ENUM('espera', 'en_atencion', 'atendido') NOT NULL DEFAULT 'espera',
    hora_llegada    DATETIME      NOT NULL,
    -- Vale 1 solo para el paciente en atención y NULL para los demás. Como es UNIQUE,
    -- la base de datos impide que haya dos pacientes en consulta al mismo tiempo,
    -- aunque dos computadoras llamen al siguiente paciente a la vez.
    atencion_unica  TINYINT GENERATED ALWAYS AS (IF(estado = 'en_atencion', 1, NULL)) STORED,
    CONSTRAINT pk_pacientes PRIMARY KEY (id_paciente),
    CONSTRAINT uq_pacientes_una_atencion UNIQUE (atencion_unica),
    CONSTRAINT ck_pacientes_prioridad CHECK (prioridad BETWEEN 1 AND 3),
    CONSTRAINT ck_pacientes_edad CHECK (edad BETWEEN 1 AND 120),
    INDEX ix_pacientes_cola (estado, hora_llegada, id_paciente)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci;

-- ---------------------------------------------------------------------
--  Consultas médicas
-- ---------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS consultas (
    id_consulta           INT UNSIGNED  NOT NULL AUTO_INCREMENT,
    id_paciente           INT UNSIGNED  NOT NULL,
    sintomas              TEXT          NULL,
    signos_vitales        TEXT          NULL,
    antecedentes          TEXT          NULL,
    observaciones         TEXT          NULL,
    impresion_diagnostica TEXT          NULL,
    estado                ENUM('borrador', 'finalizada') NOT NULL DEFAULT 'borrador',
    en_historial          TINYINT(1)    NOT NULL DEFAULT 1 COMMENT '0 = se sacó de la pila del historial para revalorarla',
    hora_inicio           DATETIME      NOT NULL,
    hora_fin              DATETIME      NULL,
    -- Solo puede existir una consulta en curso (borrador) a la vez
    borrador_unico        TINYINT GENERATED ALWAYS AS (IF(estado = 'borrador', 1, NULL)) STORED,
    CONSTRAINT pk_consultas PRIMARY KEY (id_consulta),
    CONSTRAINT uq_consultas_un_borrador UNIQUE (borrador_unico),
    CONSTRAINT fk_consultas_paciente FOREIGN KEY (id_paciente) REFERENCES pacientes (id_paciente),
    INDEX ix_consultas_historial (estado, en_historial, hora_fin)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci;

-- ---------------------------------------------------------------------
--  Indicaciones de cada consulta (diagnósticos, estudios y medicamentos)
-- ---------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS acciones_clinicas (
    id_accion       INT UNSIGNED  NOT NULL AUTO_INCREMENT,
    id_consulta     INT UNSIGNED  NOT NULL,
    tipo            ENUM('diagnostico', 'estudio', 'medicamento') NOT NULL,
    descripcion     TEXT          NOT NULL COMMENT 'Diagnóstico, estudio o nombre del medicamento',
    dosis           VARCHAR(255)  NOT NULL DEFAULT '',
    frecuencia      VARCHAR(255)  NOT NULL DEFAULT '',
    cantidad        INT UNSIGNED  NOT NULL DEFAULT 0,
    hora            DATETIME      NOT NULL,
    CONSTRAINT pk_acciones PRIMARY KEY (id_accion),
    CONSTRAINT fk_acciones_consulta FOREIGN KEY (id_consulta) REFERENCES consultas (id_consulta) ON DELETE CASCADE,
    INDEX ix_acciones_consulta (id_consulta, id_accion)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci;

-- ---------------------------------------------------------------------
--  Recetas enviadas a farmacia. Sus medicamentos son las acciones de tipo
--  'medicamento' de la consulta (no se duplican en otra tabla).
--  El folio que se muestra es 'RX-' + id_receta (empieza en RX-1000).
-- ---------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS recetas (
    id_receta       INT UNSIGNED  NOT NULL AUTO_INCREMENT,
    id_consulta     INT UNSIGNED  NOT NULL,
    id_paciente     INT UNSIGNED  NOT NULL,
    consultorio     VARCHAR(50)   NOT NULL,
    estado          ENUM('pendiente', 'despachada') NOT NULL DEFAULT 'pendiente',
    hora_emision    DATETIME      NOT NULL,
    hora_despacho   DATETIME      NULL,
    CONSTRAINT pk_recetas PRIMARY KEY (id_receta),
    CONSTRAINT uq_recetas_consulta UNIQUE (id_consulta),
    CONSTRAINT fk_recetas_consulta FOREIGN KEY (id_consulta) REFERENCES consultas (id_consulta),
    CONSTRAINT fk_recetas_paciente FOREIGN KEY (id_paciente) REFERENCES pacientes (id_paciente),
    INDEX ix_recetas_cola (estado, hora_emision, id_receta)
) ENGINE = InnoDB AUTO_INCREMENT = 1000 DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci;

-- ---------------------------------------------------------------------
--  Medicamentos iniciales (solo si el inventario está vacío)
-- ---------------------------------------------------------------------
INSERT INTO medicamentos (nombre, cantidad, categoria, caducidad)
SELECT * FROM (
    SELECT 'Ácido acetilsalicílico' AS nombre, 42 AS cantidad, 'Analgésico' AS categoria, DATE '2027-06-01' AS caducidad
    UNION ALL SELECT 'Atorvastatina', 120, 'Cardiovascular', DATE '2028-01-15'
    UNION ALL SELECT 'Nitroglicerina', 80, 'Cardiovascular', DATE '2026-12-01'
    UNION ALL SELECT 'Paracetamol', 200, 'Analgésico', DATE '2027-09-20'
) AS iniciales
WHERE NOT EXISTS (SELECT 1 FROM medicamentos);

SELECT 'Tablas listas' AS resultado,
       (SELECT COUNT(*) FROM medicamentos) AS medicamentos,
       (SELECT COUNT(*) FROM pacientes)    AS pacientes,
       (SELECT COUNT(*) FROM consultas)    AS consultas,
       (SELECT COUNT(*) FROM recetas)      AS recetas;
