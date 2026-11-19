# SIGOUAM – Requerimientos de la Aplicación

**Sistema de Gestión Operativa de Urgencias y Atención Médica**
Materia: Estructura de Datos · UTEZ · Grupo 4° A · Entrega: 02/10/2026

---

## 1. Propósito y alcance

SIGOUAM organiza el flujo de pacientes, recetas y registros clínicos de una clínica o servicio de urgencias. Su lógica se basa en cuatro estructuras de datos lineales:

| N.º | Estructura | Principio | Uso en el sistema |
|---|---|---|---|
| E1 | Cola con prioridad | FIFO + prioridad | Triage de pacientes |
| E2 | Cola simple | FIFO | Despacho de recetas en farmacia |
| E3 | Pila | LIFO | Deshacer acciones del diagnóstico |
| E4 | Pila | LIFO | Historial de consultas del día |

**Dentro del alcance:** registro y priorización de pacientes, consulta médica con receta, despacho en farmacia, historial del día, administración de usuarios y monitoreo.

**Fuera del alcance:** facturación, agenda de citas, expediente clínico completo a largo plazo, integración con otros hospitales.

---

## 2. Usuarios y roles

| Rol | Descripción | Módulos a los que accede |
|---|---|---|
| **Recepcionista** | Registra a los pacientes al llegar y les asigna nivel de triage inicial. | Triage |
| **Médico / Enfermería** | Evalúa gravedad, atiende pacientes, registra diagnósticos y emite recetas. | Triage (lectura), Consultorio Médico, Historial del día |
| **Farmacéutico** | Atiende las recetas en orden de llegada y las despacha. | Módulo Farmacia |
| **Administrador** | Gestiona usuarios y catálogos, genera reportes y supervisa el sistema. | Administración, Dashboard, vista de solo lectura de los demás módulos |

---

## 3. Requerimientos funcionales

### 3.1 Autenticación y sesión

| ID | Requerimiento | Prioridad |
|---|---|---|
| RF-01 | El sistema debe permitir iniciar sesión con usuario y contraseña. | Alta |
| RF-02 | Tras iniciar sesión, el sistema debe dirigir al usuario a la pantalla de su rol. | Alta |
| RF-03 | El sistema debe mostrar un mensaje claro cuando las credenciales sean incorrectas. | Alta |
| RF-04 | El usuario debe poder cerrar sesión desde cualquier pantalla. | Alta |
| RF-05 | Cada rol solo debe ver las pestañas y acciones que le corresponden. | Alta |

### 3.2 Módulo de Triage y Recepción (E1 – Cola con prioridad)

| ID | Requerimiento | Prioridad |
|---|---|---|
| RF-06 | Registrar a un paciente con nombre o CURP, edad, género y motivo de consulta. | Alta |
| RF-07 | Asignar nivel de triage: **Alta (Rojo), Media (Amarillo) o Baja (Verde)**. | Alta |
| RF-08 | Insertar al paciente en la cola con `enqueue()` según su prioridad; dentro del mismo nivel se respeta el orden de llegada. | Alta |
| RF-09 | Mostrar la cola ordenada por prioridad, con tiempo de espera de cada paciente. | Alta |
| RF-10 | Llamar al siguiente paciente con `dequeue()` y asignarlo a un consultorio. | Alta |
| RF-11 | Mostrar el número total de pacientes en espera. | Media |

### 3.3 Consultorio Médico (E3 – Pila de deshacer)

| ID | Requerimiento | Prioridad |
|---|---|---|
| RF-12 | Mostrar la ficha del paciente en atención: nombre, CURP, edad, alergias y triage. | Alta |
| RF-13 | Registrar la evaluación clínica: síntomas, signos vitales, impresión diagnóstica, antecedentes y observaciones. | Alta |
| RF-14 | Capturar diagnósticos, estudios y medicamentos (con dosis y frecuencia) como acciones numeradas. | Alta |
| RF-15 | Cada acción capturada se guarda en la pila con `push()`. | Alta |
| RF-16 | El botón **Deshacer** revierte la última acción con `pop()`, de forma secuencial. | Alta |
| RF-17 | Permitir guardar un borrador de la consulta sin finalizarla. | Media |
| RF-18 | Finalizar la consulta y enviar la receta a farmacia. | Alta |
| RF-19 | Mostrar alertas clínicas relevantes (por ejemplo, indicaciones de monitoreo). | Baja |

### 3.4 Historial de consultas del día (E4 – Pila de historial)

| ID | Requerimiento | Prioridad |
|---|---|---|
| RF-20 | Al finalizar una consulta, apilarla en el historial con `push()`. | Alta |
| RF-21 | Mostrar el historial con la consulta más reciente en el tope. | Alta |
| RF-22 | Permitir ver la última consulta con `peek()` sin retirarla. | Media |
| RF-23 | Permitir retirar la consulta del tope con `pop()` para reevaluarla. | Media |

### 3.5 Módulo de Farmacia (E2 – Cola FIFO)

| ID | Requerimiento | Prioridad |
|---|---|---|
| RF-24 | Recibir las recetas enviadas desde los consultorios con `enqueue()`. | Alta |
| RF-25 | Mostrar la fila de recetas pendientes en orden estricto de emisión. | Alta |
| RF-26 | Mostrar el detalle de la receta: folio, paciente, medicamentos, dosis y cantidad. | Alta |
| RF-27 | Despachar la receta más antigua con `dequeue()` y registrar la entrega. | Alta |
| RF-28 | Mostrar el estado de la farmacia y el tiempo estimado de despacho. | Media |
| RF-29 | Consultar el inventario de medicamentos y avisar cuando haya poca existencia. | Baja |

### 3.6 Administración

| ID | Requerimiento | Prioridad |
|---|---|---|
| RF-30 | Crear, editar, desactivar y listar usuarios con su rol. | Alta |
| RF-31 | Gestionar el catálogo de médicos (cédula, especialidad, consultorio). | Media |
| RF-32 | Gestionar el catálogo de medicamentos. | Media |
| RF-33 | Generar reportes de tiempos de espera, pacientes atendidos y recetas despachadas. | Media |

### 3.7 Dashboard y monitoreo

| ID | Requerimiento | Prioridad |
|---|---|---|
| RF-34 | Mostrar en tiempo real pacientes en espera, atendidos del día y recetas pendientes. | Media |
| RF-35 | Mostrar los tiempos promedio de espera y de consulta. | Media |
| RF-36 | Mostrar la distribución de pacientes por nivel de triage. | Baja |

---

## 4. Datos que maneja el sistema

| Entidad | Atributos |
|---|---|
| **Paciente** | ID/CURP, nombre completo, edad, género, alergias, nivel de triage, motivo de consulta, hora de llegada |
| **Médico** | Cédula profesional, nombre completo, especialidad, consultorio asignado |
| **Receta / Medicamento** | Folio, ID del paciente, nombre del medicamento, dosis, frecuencia, cantidad, estado (pendiente / despachada) |
| **Consulta** | ID, paciente, médico, signos vitales, síntomas, impresión diagnóstica, acciones registradas, hora de inicio y fin |
| **Usuario** | Usuario, contraseña (cifrada), rol, estado (activo / inactivo) |

---

## 5. Requerimientos no funcionales

| ID | Categoría | Requerimiento |
|---|---|---|
| RNF-01 | Usabilidad | La interfaz debe estar en español y ser comprensible sin capacitación extensa. |
| RNF-02 | Usabilidad | Los niveles de triage deben distinguirse por color y por texto, no solo por color. |
| RNF-03 | Rendimiento | Las operaciones de las colas y pilas deben responder de forma inmediata (menos de 1 segundo). |
| RNF-04 | Seguridad | Las contraseñas se almacenan cifradas y cada rol accede solo a sus módulos. |
| RNF-05 | Privacidad | Los datos clínicos solo son visibles para el personal autorizado. |
| RNF-06 | Consistencia | Todas las pantallas comparten el mismo estilo visual, navegación y componentes. |
| RNF-07 | Compatibilidad | La aplicación debe funcionar en navegadores actuales de escritorio. |
| RNF-08 | Disponibilidad | El sistema debe indicar su estado de servicio (operativo / con fallas). |
| RNF-09 | Mantenibilidad | Cada estructura de datos debe implementarse como un módulo independiente y reutilizable. |

---

## 6. Reglas de negocio

1. Un paciente de prioridad **Alta** siempre se atiende antes que uno de prioridad **Media**, y este antes que uno de prioridad **Baja**.
2. Entre pacientes del mismo nivel se atiende según el orden de llegada.
3. Las recetas se despachan estrictamente en el orden en que fueron emitidas.
4. Solo se puede deshacer la **última** acción registrada; no se puede revertir una acción intermedia.
5. Una receta solo llega a farmacia cuando el médico finaliza la consulta.
6. Una vez despachada, una receta no puede volver a la fila.
7. Cada consulta finalizada pasa al historial del día del médico.

---

## 7. Pantallas de la aplicación

| N.º | Pantalla | Rol | Estructura | Estado |
|---|---|---|---|---|
| P1 | Inicio de sesión | Todos | – | Pendiente |
| P2 | Triage y Recepción | Recepcionista | E1 | Pendiente |
| P3 | Consultorio Médico | Médico | E1, E3 | **Listo (referencia)** |
| P4 | Historial de consultas del día | Médico | E4 | Pendiente |
| P5 | Módulo Farmacia | Farmacéutico | E2 | Pendiente |
| P6 | Administración (usuarios y catálogos) | Administrador | – | Pendiente |
| P7 | Dashboard y reportes | Administrador | E1, E2 | Pendiente |

---

## 8. Criterios de aceptación

- **Triage:** al registrar un paciente Rojo después de uno Verde, el Rojo es llamado primero.
- **Farmacia:** si llegan las recetas A, B y C en ese orden, se despachan A, B y C.
- **Deshacer:** si el médico captura tres acciones y presiona Deshacer una vez, queda la primera y la segunda, y se retira solo la tercera.
- **Historial:** tras finalizar las consultas 1, 2 y 3, el tope del historial muestra la consulta 3.
- **Roles:** un farmacéutico no puede abrir el módulo de Administración.
