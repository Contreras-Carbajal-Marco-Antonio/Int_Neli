-- =====================================================================
--  SIGOUAM - Datos de prueba
--
--  ¡OJO! BORRA todos los pacientes, consultas, recetas y medicamentos que
--  haya y carga un escenario conocido para probar el flujo y las validaciones.
--  No toca la tabla roles (las contraseñas del login siguen igual).
--  Úsalo solo en la base de desarrollo (sigouam_dev) o en tu XAMPP.
--
--  Cargar:  en phpMyAdmin elegir la base > pestaña SQL > pegar todo > Continuar
--           (o: mysql -u USUARIO -p sigouam_dev < database/datos_prueba.sql)
--  Las horas se calculan desde NOW(): los pacientes "llegaron hace X minutos".
--
--  Escenario que queda:
--   TRIAGE (6 en espera). Orden en que los llama "Llamar siguiente":
--     1. Mariana Torres  (Alta,  llegó hace 25 min)   alergia: Penicilina
--     2. José Hernández  (Alta,  llegó hace 10 min)
--     3. Lucía Ramírez   (Media, llegó hace 40 min)
--     4. Sofía Castillo  (Media, llegó hace 15 min)
--     5. Pedro Gómez     (Baja,  llegó hace 55 min)
--     6. Raúl Mendoza    (Baja,  llegó hace 5 min)
--   HISTORIAL DE HOY (4 consultas; la cima es la más reciente: Andrés Ruiz)
--     Carmen Ortiz  -> receta RX ya despachada (Amoxicilina)
--     Miguel Flores -> receta PENDIENTE (Ibuprofeno x10)          <- 1a en farmacia
--     Elena Vargas  -> receta PENDIENTE (Nitroglicerina x10, Losartán x30) <- 2a en farmacia
--                      Losartán solo tiene 12: el despacho debe FALLAR hasta surtir inventario
--     Andrés Ruiz   -> sin medicamentos (no genera receta)
--   AYER: Roberto Silva (no debe salir en el historial del día)
--   INVENTARIO: 13 medicamentos; Loratadina agotada (0), varios con existencia
--     baja (<= 50) y Nitroglicerina ya caducada (2026-12-01).
-- =====================================================================

SET @ahora = NOW();

-- ---------------------------------------------------------------------
--  Limpieza (orden por las llaves foráneas)
-- ---------------------------------------------------------------------
DELETE FROM recetas;
DELETE FROM acciones_clinicas;
DELETE FROM consultas;
DELETE FROM pacientes;
DELETE FROM medicamentos;

-- ---------------------------------------------------------------------
--  Inventario
-- ---------------------------------------------------------------------
INSERT INTO medicamentos (nombre, categoria, cantidad, caducidad) VALUES
    ('Paracetamol',            'Analgésico',        180, '2027-09-20'),
    ('Ibuprofeno',             'Antiinflamatorio',   45, '2028-03-01'),
    ('Amoxicilina',            'Antibiótico',        79, '2027-05-10'),
    ('Omeprazol',              'Gastrointestinal',  120, '2028-02-14'),
    ('Loratadina',             'Antihistamínico',     0, '2027-11-30'),
    ('Losartán',               'Antihipertensivo',   12, '2027-08-08'),
    ('Metformina',             'Antidiabético',     200, '2028-06-30'),
    ('Salbutamol',             'Broncodilatador',     8, '2027-01-15'),
    ('Nitroglicerina',         'Cardiovascular',     80, '2026-12-01'),
    ('Ácido acetilsalicílico', 'Analgésico',         42, '2027-06-01'),
    ('Atorvastatina',          'Cardiovascular',    120, '2028-01-15'),
    ('Diclofenaco',            'Antiinflamatorio',   60, '2027-10-05'),
    ('Ceftriaxona',            'Antibiótico',        25, '2027-04-22');

-- ---------------------------------------------------------------------
--  Pacientes en espera (cola de triage)
-- ---------------------------------------------------------------------
INSERT INTO pacientes (nombre_o_curp, edad, genero, motivo, prioridad, alergias, estado, hora_llegada) VALUES
    ('Mariana Torres',  34, 'Femenino',  'Dolor abdominal intenso en el lado derecho', 1, 'Penicilina',   'espera', @ahora - INTERVAL 25 MINUTE),
    ('José Hernández',  67, 'Masculino', 'Dificultad para respirar',                  1, 'No referidas', 'espera', @ahora - INTERVAL 10 MINUTE),
    ('Lucía Ramírez',    8, 'Femenino',  'Fiebre de 39 °C desde ayer',                2, 'No referidas', 'espera', @ahora - INTERVAL 40 MINUTE),
    ('Sofía Castillo',  22, 'Femenino',  'Migraña con náuseas',                       2, 'Ibuprofeno',   'espera', @ahora - INTERVAL 15 MINUTE),
    ('Pedro Gómez',     45, 'Masculino', 'Esguince de tobillo',                       3, 'No referidas', 'espera', @ahora - INTERVAL 55 MINUTE),
    ('Raúl Mendoza',    51, 'Masculino', 'Revisión de presión arterial',              3, 'No referidas', 'espera', @ahora - INTERVAL 5 MINUTE);

-- ---------------------------------------------------------------------
--  Consulta de AYER (no debe aparecer en el historial del día)
-- ---------------------------------------------------------------------
INSERT INTO pacientes (nombre_o_curp, edad, genero, motivo, prioridad, estado, consultorio, hora_llegada)
VALUES ('Roberto Silva', 58, 'Masculino', 'Control de diabetes', 3, 'atendido', 'Consultorio 01', @ahora - INTERVAL 1 DAY - INTERVAL 2 HOUR);
SET @p = LAST_INSERT_ID();
INSERT INTO consultas (id_paciente, sintomas, signos_vitales, antecedentes, observaciones, estado, hora_inicio, hora_fin)
VALUES (@p, 'Sed excesiva y cansancio', 'TA 130/85, FC 78, Glucosa 180 mg/dL', 'Diabetes tipo 2 desde 2019', 'Ajustar dieta', 'finalizada',
        @ahora - INTERVAL 1 DAY - INTERVAL 100 MINUTE, @ahora - INTERVAL 1 DAY - INTERVAL 80 MINUTE);
SET @c = LAST_INSERT_ID();
INSERT INTO acciones_clinicas (id_consulta, tipo, descripcion, dosis, frecuencia, cantidad, hora) VALUES
    (@c, 'diagnostico', 'Diabetes mellitus tipo 2 descontrolada', '', '', 0, @ahora - INTERVAL 1 DAY - INTERVAL 90 MINUTE),
    (@c, 'medicamento', 'Metformina', '850 mg', 'Cada 12 horas', 60, @ahora - INTERVAL 1 DAY - INTERVAL 85 MINUTE);
INSERT INTO recetas (id_consulta, id_paciente, consultorio, estado, hora_emision, hora_despacho)
VALUES (@c, @p, 'Consultorio 01', 'despachada', @ahora - INTERVAL 1 DAY - INTERVAL 80 MINUTE, @ahora - INTERVAL 1 DAY - INTERVAL 60 MINUTE);

-- ---------------------------------------------------------------------
--  Consultas de HOY (pila del historial, de la más antigua a la más reciente)
-- ---------------------------------------------------------------------
-- 1) Carmen Ortiz: receta ya despachada
INSERT INTO pacientes (nombre_o_curp, edad, genero, motivo, prioridad, estado, consultorio, hora_llegada)
VALUES ('Carmen Ortiz', 29, 'Femenino', 'Dolor de garganta y fiebre', 2, 'atendido', 'Consultorio 02', @ahora - INTERVAL 180 MINUTE);
SET @p = LAST_INSERT_ID();
INSERT INTO consultas (id_paciente, sintomas, signos_vitales, antecedentes, observaciones, estado, hora_inicio, hora_fin)
VALUES (@p, 'Odinofagia, fiebre de 38.5 °C', 'TA 115/75, FC 92, Temp 38.5 °C', 'Sin antecedentes relevantes', 'Reposo e hidratación', 'finalizada',
        @ahora - INTERVAL 170 MINUTE, @ahora - INTERVAL 155 MINUTE);
SET @c = LAST_INSERT_ID();
INSERT INTO acciones_clinicas (id_consulta, tipo, descripcion, dosis, frecuencia, cantidad, hora) VALUES
    (@c, 'diagnostico', 'Faringoamigdalitis bacteriana', '', '', 0, @ahora - INTERVAL 165 MINUTE),
    (@c, 'medicamento', 'Amoxicilina', '500 mg', 'Cada 8 horas por 7 días', 21, @ahora - INTERVAL 160 MINUTE);
INSERT INTO recetas (id_consulta, id_paciente, consultorio, estado, hora_emision, hora_despacho)
VALUES (@c, @p, 'Consultorio 02', 'despachada', @ahora - INTERVAL 155 MINUTE, @ahora - INTERVAL 140 MINUTE);

-- 2) Miguel Flores: receta PENDIENTE (primera de la cola de farmacia; sí alcanza)
INSERT INTO pacientes (nombre_o_curp, edad, genero, motivo, prioridad, estado, consultorio, hora_llegada)
VALUES ('Miguel Flores', 40, 'Masculino', 'Dolor de espalda baja', 3, 'atendido', 'Consultorio 02', @ahora - INTERVAL 120 MINUTE);
SET @p = LAST_INSERT_ID();
INSERT INTO consultas (id_paciente, sintomas, signos_vitales, antecedentes, observaciones, estado, hora_inicio, hora_fin)
VALUES (@p, 'Dolor lumbar al cargar peso', 'TA 120/80, FC 72', 'Trabajo de oficina, sedentarismo', 'Ejercicios de estiramiento', 'finalizada',
        @ahora - INTERVAL 105 MINUTE, @ahora - INTERVAL 90 MINUTE);
SET @c = LAST_INSERT_ID();
INSERT INTO acciones_clinicas (id_consulta, tipo, descripcion, dosis, frecuencia, cantidad, hora) VALUES
    (@c, 'diagnostico', 'Lumbalgia mecánica', '', '', 0, @ahora - INTERVAL 100 MINUTE),
    (@c, 'medicamento', 'Ibuprofeno', '400 mg', 'Cada 8 horas', 10, @ahora - INTERVAL 95 MINUTE);
INSERT INTO recetas (id_consulta, id_paciente, consultorio, estado, hora_emision)
VALUES (@c, @p, 'Consultorio 02', 'pendiente', @ahora - INTERVAL 90 MINUTE);

-- 3) Elena Vargas: receta PENDIENTE que NO alcanza (Losartán: pide 30, hay 12)
INSERT INTO pacientes (nombre_o_curp, edad, genero, motivo, prioridad, alergias, estado, consultorio, hora_llegada)
VALUES ('Elena Vargas', 72, 'Femenino', 'Dolor en el pecho al caminar', 1, 'Sulfas', 'atendido', 'Consultorio 01', @ahora - INTERVAL 80 MINUTE);
SET @p = LAST_INSERT_ID();
INSERT INTO consultas (id_paciente, sintomas, signos_vitales, antecedentes, observaciones, estado, hora_inicio, hora_fin)
VALUES (@p, 'Dolor opresivo en el pecho con el esfuerzo', 'TA 150/95, FC 88, SatO2 95%', 'Hipertensión arterial', 'Cita con cardiología', 'finalizada',
        @ahora - INTERVAL 75 MINUTE, @ahora - INTERVAL 60 MINUTE);
SET @c = LAST_INSERT_ID();
INSERT INTO acciones_clinicas (id_consulta, tipo, descripcion, dosis, frecuencia, cantidad, hora) VALUES
    (@c, 'diagnostico', 'Angina de pecho estable', '', '', 0, @ahora - INTERVAL 72 MINUTE),
    (@c, 'estudio', 'Electrocardiograma', '', '', 0, @ahora - INTERVAL 70 MINUTE),
    (@c, 'medicamento', 'Nitroglicerina', '0.4 mg sublingual', 'Si hay dolor', 10, @ahora - INTERVAL 68 MINUTE),
    (@c, 'medicamento', 'Losartán', '50 mg', 'Cada 24 horas', 30, @ahora - INTERVAL 66 MINUTE);
INSERT INTO recetas (id_consulta, id_paciente, consultorio, estado, hora_emision)
VALUES (@c, @p, 'Consultorio 01', 'pendiente', @ahora - INTERVAL 60 MINUTE);

-- 4) Andrés Ruiz: sin medicamentos (no genera receta). Es la cima del historial.
INSERT INTO pacientes (nombre_o_curp, edad, genero, motivo, prioridad, estado, consultorio, hora_llegada)
VALUES ('Andrés Ruiz', 19, 'Masculino', 'Corte en la mano', 2, 'atendido', 'Consultorio 02', @ahora - INTERVAL 50 MINUTE);
SET @p = LAST_INSERT_ID();
INSERT INTO consultas (id_paciente, sintomas, signos_vitales, antecedentes, observaciones, estado, hora_inicio, hora_fin)
VALUES (@p, 'Herida de 2 cm en palma izquierda', 'TA 118/76, FC 80', 'Vacuna antitetánica vigente', 'Curación diaria', 'finalizada',
        @ahora - INTERVAL 45 MINUTE, @ahora - INTERVAL 35 MINUTE);
SET @c = LAST_INSERT_ID();
INSERT INTO acciones_clinicas (id_consulta, tipo, descripcion, dosis, frecuencia, cantidad, hora) VALUES
    (@c, 'diagnostico', 'Herida superficial sin compromiso tendinoso', '', '', 0, @ahora - INTERVAL 40 MINUTE),
    (@c, 'estudio', 'Revisión de herida en 48 horas', '', '', 0, @ahora - INTERVAL 38 MINUTE);

-- ---------------------------------------------------------------------
--  Resumen
-- ---------------------------------------------------------------------
SELECT (SELECT COUNT(*) FROM pacientes WHERE estado = 'espera') AS en_espera,
       (SELECT COUNT(*) FROM consultas WHERE estado = 'finalizada' AND hora_fin >= CURDATE()) AS consultas_hoy,
       (SELECT COUNT(*) FROM recetas WHERE estado = 'pendiente') AS recetas_pendientes,
       (SELECT COUNT(*) FROM medicamentos WHERE activo = 1) AS medicamentos;
