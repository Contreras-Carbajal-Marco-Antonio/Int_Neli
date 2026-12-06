# SIGOUAM — Flujo y funcionamiento del sistema

**Sistema de Gestión Operativa de Urgencias y Atención Médica**
Materia: Estructura de Datos · UTEZ · Grupo 4° A

---

## 1. ¿De qué trata?

SIGOUAM simula el recorrido de un paciente por el área de urgencias de un hospital:

1. **Llega** y se registra en recepción (Triage), donde se le asigna una prioridad.
2. **Espera** su turno: los más graves pasan primero.
3. **Es atendido** en un consultorio, donde el médico registra diagnóstico, estudios y medicamentos.
4. **Su receta** viaja a farmacia y se despacha en orden de llegada.
5. **La consulta** queda guardada en el historial del día.

La idea central del proyecto es que **cada parte del proceso usa una estructura de datos lineal distinta**, programada a mano (sin `ArrayList`, `LinkedList`, `PriorityQueue`, `Stack`, `Arrays.sort()` ni `Collections`).

---

## 2. Estructuras de datos utilizadas

| ID | Estructura | Principio | ¿Dónde se usa? | Clase |
|---|---|---|---|---|
| **E1** | Cola con prioridad | Prioridad + FIFO | Pacientes en espera de Triage | `ColaPrioridad` |
| **E2** | Cola simple | FIFO | Recetas pendientes en Farmacia | `Cola<T>` |
| **E3** | Pila | LIFO | Acciones de la consulta (botón *Deshacer*) | `Pila<T>` |
| **E4** | Pila | LIFO | Historial de consultas del día | `Pila<T>` |
| — | Lista enlazada | Secuencial | Catálogo de medicamentos (CRUD) | `Lista<T>` |
| — | Merge Sort | Divide y vencerás | Ordenar el inventario | `MergeSort` |
| — | Búsqueda binaria | Divide a la mitad | Buscar medicamentos por nombre o ID | `BusquedaBinaria` |

Todas se construyen sobre un mismo bloque básico: **`Nodo<T>`**, que guarda un valor y la referencia al siguiente nodo.

### ¿Por qué cada estructura?

- **Triage → Cola con prioridad:** en urgencias no se atiende por orden de llegada, sino por gravedad. Un paciente con prioridad **Alta (1)** siempre pasa antes que uno **Media (2)**, y este antes que uno **Baja (3)**. Entre pacientes del mismo nivel, sí se respeta quién llegó primero.
- **Farmacia → Cola FIFO:** las recetas se entregan en el orden exacto en que se emitieron; nadie se "mete en la fila".
- **Consultorio → Pila (deshacer):** si el médico se equivoca, solo puede deshacer **la última** acción, igual que el *Ctrl+Z* de un editor.
- **Historial → Pila:** la consulta más reciente queda arriba (el "tope"), que es la que normalmente se quiere revisar.

### Complejidad de las operaciones principales

| Operación | Complejidad | Explicación |
|---|---|---|
| `ColaPrioridad.agregar()` | O(n) | Recorre la cola hasta encontrar el lugar según la prioridad |
| `ColaPrioridad.atender()` | O(1) | Siempre saca el primero |
| `Cola.agregar()` / `Cola.atender()` | O(1) | Tiene referencia al primero y al último |
| `Pila.push()` / `Pila.pop()` / `peek()` | O(1) | Todo ocurre en la cima |
| `Lista.agregar()` / `obtener(i)` | O(n) | Hay que recorrer los nodos |
| `MergeSort.ordenar()` | O(n log n) | En todos los casos; además es estable |
| `BusquedaBinaria.buscar()` | O(log n) | En cada paso descarta la mitad (requiere arreglo ordenado) |

---

## 3. Arquitectura (cómo está construido)

| Capa | Tecnología | Archivos |
|---|---|---|
| Vistas | JSP + HTML + CSS | `index.jsp`, `Triage.jsp`, `Consultorio_Medico.jsp`, `Historial.jsp`, `Farmacia.jsp`, `Administracion.jsp`, `Css/Style.css` |
| Controladores | Servlets (Jakarta EE) | `TriageServlet`, `ConsultorioServlet`, `HistorialServlet`, `FarmaciaServlet`, `MedicamentoServlet` |
| Almacén de datos | Memoria del servidor (`ServletContext`) | `SigouamStore`, `SigouamContextListener` |
| Modelos | Clases Java | `Paciente`, `Consulta`, `AccionClinica`, `Receta`, `Medicamento` |
| Estructuras y algoritmos | Clases propias | `Nodo`, `Lista`, `Cola`, `ColaPrioridad`, `Pila`, `MergeSort`, `BusquedaBinaria` |

### Cómo viaja una petición

```
Navegador ──(formulario POST)──► Servlet ──► modifica la estructura en SigouamStore
    ▲                                                     │
    └────────── redirect a index.jsp?vista=... ◄──────────┘
                     │
                     └─► index.jsp incluye la vista (Triage.jsp, Farmacia.jsp, ...)
                         y la vista lee las estructuras para mostrarlas
```

- **`index.jsp`** es el "marco" de la aplicación: dibuja el encabezado, las pestañas y el pie, y según el parámetro `?vista=` incluye la página que corresponde.
- Los **servlets** reciben las acciones (registrar, llamar, despachar…), cambian los datos y **redirigen** de vuelta a la vista. Así, al recargar la página no se reenvía el formulario dos veces (patrón *Post/Redirect/Get*).
- **`SigouamContextListener`** se ejecuta al arrancar el servidor y crea todas las estructuras vacías, más 4 medicamentos de ejemplo.
- Los datos viven en la **memoria del servidor**: son compartidos por todos los usuarios, pero **se pierden al reiniciar** Tomcat (no hay base de datos).

---

## 4. Flujo completo del sistema

```mermaid
flowchart LR
    A[Paciente llega] --> B["TRIAGE<br/>registrar con prioridad<br/>(E1: enqueue)"]
    B --> C["Cola con prioridad<br/>Alta > Media > Baja"]
    C -->|Llamar siguiente<br/>E1: dequeue| D["CONSULTORIO<br/>evaluación + acciones<br/>(E3: push / pop)"]
    D -->|Finalizar| E["HISTORIAL<br/>(E4: push)"]
    D -->|Finalizar, si hay medicamentos| F["FARMACIA<br/>cola de recetas<br/>(E2: enqueue)"]
    F -->|Confirmar entrega<br/>E2: dequeue| G["Receta despachada<br/>se descuenta inventario"]
    H["ADMINISTRACIÓN<br/>catálogo de medicamentos<br/>(Lista + MergeSort + Búsqueda binaria)"] -.-> D
    H -.-> G
```

### Paso a paso

1. **Registro (Triage).** El recepcionista captura nombre o CURP, edad, género, motivo y prioridad. El paciente se inserta en la `ColaPrioridad` en el lugar que le corresponde.
2. **Llamar al siguiente (Triage).** Se elige un consultorio y se presiona *Llamar siguiente paciente*. Se saca al **primero de la cola** (el más urgente), se le asigna el consultorio, se crea una consulta en borrador y se vacía la pila de acciones.
3. **Consulta (Consultorio Médico).** El médico llena la evaluación clínica (síntomas, signos vitales, impresión diagnóstica, antecedentes, observaciones). Cada diagnóstico, estudio o medicamento que agrega se apila con `push()`. Si se equivoca, *Deshacer* hace `pop()` de la última acción. *Guardar borrador* guarda los campos sin cerrar la consulta.
4. **Finalizar consulta.** Al presionar *Finalizar y enviar a farmacia*:
   - Las acciones de la pila se copian en orden cronológico a la consulta.
   - Los **medicamentos** (solo esos; no diagnósticos ni estudios) forman una **receta** con folio `RX-1000`, `RX-1001`, … que entra a la cola de farmacia.
   - La consulta se apila en el **historial** (E4).
   - Sube el contador de *Atendidos hoy* y el consultorio queda libre.
5. **Despacho (Farmacia).** El farmacéutico ve la receta más antigua y presiona *Confirmar entrega*: la receta sale de la cola (`dequeue`) y se **descuentan del inventario** las cantidades recetadas (sin bajar de 0).
6. **Historial.** Muestra las consultas del día, la más reciente arriba. Con `peek()` se ve el tope sin retirarlo, y con `pop()` se puede retirar.
7. **Administración.** En cualquier momento se puede dar de alta, editar o eliminar medicamentos, ordenarlos (Merge Sort) y buscarlos por nombre (búsqueda binaria).

---

## 5. Las vistas, una por una

### 5.1 Triage y Recepción — `Triage.jsp` → `TriageServlet` (E1)
- **Izquierda:** formulario para registrar o editar paciente, con selector de prioridad (Alta / Media / Baja).
- **Derecha:** lista de espera ordenada por prioridad, con hora de llegada y minutos de espera. Muestra el total de pacientes, cuántos son de prioridad alta y la espera promedio.
- **Acciones:** registrar, editar (✏️), eliminar (🗑) y *Llamar siguiente paciente*.
- **Por qué existe:** es la puerta de entrada del sistema y la única vista donde se alimenta la cola con prioridad.

### 5.2 Consultorio Médico — `Consultorio_Medico.jsp` → `ConsultorioServlet` (E3)
- **Izquierda:** pacientes en espera (solo lectura, para que el médico sepa cuántos faltan).
- **Derecha:** ficha del paciente en atención (edad, alergias, prioridad), evaluación clínica y la lista de acciones con *Añadir (push)* y *Deshacer (pop)*.
- **Por qué existe:** es donde se genera la información clínica, y de aquí salen las recetas (hacia Farmacia) y las consultas (hacia el Historial).

### 5.3 Historial — `Historial.jsp` → `HistorialServlet` (E4)
- **Izquierda:** el tope de la pila (`peek`), con resumen, síntomas, signos y número de acciones, y el botón para retirarlo (`pop`).
- **Derecha:** la pila completa, con la consulta más reciente marcada como **TOP**.
- **Por qué existe:** es la única vista donde se ve la estructura E4 funcionando.

### 5.4 Módulo Farmacia — `Farmacia.jsp` → `FarmaciaServlet` (E2)
- **Izquierda:** recetas pendientes en orden de emisión, con un tiempo estimado (3 min por receta).
- **Derecha:** detalle de la receta siguiente, con la existencia de cada medicamento en inventario y el botón *Confirmar entrega*.
- **Sub-vista *Ver inventario*:** inventario de solo lectura, ordenable con Merge Sort; resalta en amarillo los medicamentos con **50 unidades o menos**.
- **Por qué existe:** cierra el ciclo del paciente y demuestra la cola FIFO.

### 5.5 Administración — `Administracion.jsp` → `MedicamentoServlet`
- **Arriba:** tarjetas de resumen (medicamentos, pacientes en espera, recetas pendientes, atendidos hoy).
- **Tabla:** catálogo de medicamentos con búsqueda por nombre (binaria) y orden por ID, nombre, cantidad o caducidad (Merge Sort), ascendente o descendente.
- **Formulario:** alta y edición de medicamentos.
- **Por qué existe:** es donde se demuestran la `Lista` enlazada (CRUD), el Merge Sort y la búsqueda binaria, y además alimenta el inventario que usan Consultorio y Farmacia.

---

## 6. Reglas de negocio implementadas

1. Prioridad **Alta** antes que **Media**, y **Media** antes que **Baja**.
2. Dentro de la misma prioridad se atiende por **orden de llegada**.
3. Al editar la prioridad de un paciente, este se **reacomoda** en la cola.
4. Las recetas se despachan **estrictamente en orden de emisión**.
5. Solo se puede **deshacer la última acción** registrada.
6. Una receta solo llega a farmacia cuando el médico **finaliza** la consulta, y solo si incluye **al menos un medicamento**.
7. Una receta despachada **no regresa** a la cola.
8. Al despachar se descuenta el inventario (mínimo 1 unidad por medicamento y nunca por debajo de 0).
9. Un medicamento con **50 unidades o menos** se marca como existencia baja.
10. La búsqueda de medicamentos **no distingue mayúsculas ni acentos** ("acido" encuentra "Ácido acetilsalicílico").

---

## 7. Cómo ejecutarlo

**Requisitos:** JDK 17 o superior y Apache Tomcat 10.1 (usa Jakarta Servlet 6).

- **Desde IntelliJ:** configurar Tomcat 10.1 como servidor y ejecutar el artefacto *war exploded*.
- **Desde consola:**
  ```bash
  mvnw.cmd clean package
  ```
  Esto genera `target/Int_Nelida-1.0-SNAPSHOT.war`. Copiarlo a la carpeta `webapps` de Tomcat y abrir `http://localhost:8080/Int_Nelida-1.0-SNAPSHOT/`.

> Como los datos viven en memoria, **cada vez que se reinicia el servidor el sistema empieza vacío** (solo con los 4 medicamentos de ejemplo).

---

## 8. Guion sugerido para la demostración (≈ 5 minutos)

| # | Vista | Qué hacer | Qué explicar |
|---|---|---|---|
| 1 | Triage | Registrar 3 pacientes **en este orden**: uno *Baja*, uno *Media* y uno *Alta*. | Aunque el de prioridad Alta llegó al último, aparece **primero**: es la cola con prioridad (E1). |
| 2 | Triage | Registrar otro paciente *Media*. | Queda **detrás** del primer Media: dentro del mismo nivel se respeta el orden de llegada (FIFO). |
| 3 | Triage | Editar al paciente *Baja* y cambiarlo a *Alta*. | Se reacomoda solo en la cola. |
| 4 | Triage | *Llamar siguiente paciente*. | Sale el primero de la cola (`dequeue`). |
| 5 | Consultorio | Agregar un diagnóstico y dos medicamentos (por ejemplo Paracetamol y Atorvastatina). | Cada acción es un `push()` en la pila (E3). |
| 6 | Consultorio | Presionar *Deshacer*. | Se quita **solo la última** acción (`pop`, LIFO). |
| 7 | Consultorio | *Finalizar y enviar a farmacia*. | Se genera la receta (E2) y la consulta se apila en el historial (E4). |
| 8 | Historial | Mostrar el tope. | `peek()`: la consulta más reciente está arriba. |
| 9 | Farmacia | Repetir 4–7 con otro paciente para tener 2 recetas y mostrar la cola. Luego *Confirmar entrega*. | Sale la receta **más antigua** (FIFO) y baja el inventario. |
| 10 | Administración | Ordenar por *Cantidad* y buscar "para". | Merge Sort y búsqueda binaria sobre el catálogo (lista enlazada). |

---

## 9. Preguntas que probablemente harán

**¿Por qué no usaron `ArrayList` o `PriorityQueue`?**
Porque el objetivo de la materia es implementar las estructuras. Todas están hechas con nodos enlazados en el paquete `Adicionales`.

**¿Cómo garantiza la cola con prioridad que se respete el orden de llegada?**
Al insertar, el nuevo paciente avanza mientras el siguiente tenga **igual o mayor** urgencia (`<=` en la comparación). Así queda **detrás** de los de su mismo nivel que ya estaban.

**¿Por qué la búsqueda binaria necesita Merge Sort?**
La búsqueda binaria solo funciona sobre datos ordenados. Antes de buscar por nombre, el catálogo se copia a un arreglo y se ordena por nombre con Merge Sort. La búsqueda por ID no necesita ordenar, porque los IDs se asignan de forma consecutiva y la lista siempre queda en ese orden.

**¿Por qué Merge Sort y no otro algoritmo?**
Es O(n log n) en todos los casos (no tiene "peor caso" lento como Quick Sort) y es **estable**: si dos medicamentos tienen la misma cantidad, conservan su orden original.

**¿Dónde se guardan los datos?**
En el `ServletContext`, la memoria compartida de la aplicación en el servidor. No hay base de datos, así que se pierden al reiniciar.

---

## 10. Alcance y limitaciones conocidas

Conviene tenerlas claras por si las preguntan:

| Tema | Situación actual |
|---|---|
| Inicio de sesión y roles | **No implementado.** Todas las pestañas son visibles para todos (el documento de requerimientos sí los contemplaba). |
| Persistencia | Solo en memoria; se pierde al reiniciar el servidor. |
| Consultorios simultáneos | El sistema maneja **un solo paciente en atención** a la vez. Si se llama a otro paciente sin finalizar la consulta actual, la consulta en curso se **pierde** (no vuelve a la cola ni pasa al historial). |
| *Retirar consulta* (pop del historial) | Saca la consulta de la pila, pero **no se muestra en ninguna parte** para reevaluarla; en la práctica la consulta se elimina. |
| Catálogo de médicos y reportes | No implementados. |
| Navegadores | El resaltado de la prioridad usa CSS `:has()`, que necesita un navegador actual (Chrome/Edge 105+, Firefox 121+). |

---

## 11. Valoración de las vistas: ¿sobra alguna?

**Ninguna de las 5 pestañas se debe eliminar**, porque cada una es la única donde se ve funcionando una estructura (ver la sección 5 para el detalle de cada vista).

Sí hay **partes dentro de las vistas** que se pueden quitar o simplificar:

| Elemento | Recomendación | Motivo |
|---|---|---|
| Barra de sub-pestañas de Administración (botón *Medicamentos*) | **Quitar** | Tiene una sola pestaña que no hace nada y repite la etiqueta *Medicamentos* de arriba a la derecha. Parece un elemento "activo" sin serlo. |
| *Ver inventario* en Farmacia | **Conservar** (opcional quitarlo) | Repite en solo lectura la tabla de Administración, pero al farmacéutico le sirve ver la existencia sin salir de su módulo. Es la única pieza que se podría eliminar sin perder ninguna estructura. |

---

## 12. Recomendaciones antes de presentar

1. **Finaliza siempre la consulta antes de llamar al siguiente paciente.** Así evitas la pérdida de datos descrita en la sección 10 (*Consultorios simultáneos*).
2. **No uses *Retirar consulta* del Historial durante la demo**, o aclara que por ahora solo elimina el tope de la pila (`pop`), sin mostrarlo para reevaluar.

Ambas fallas se pueden corregir con pocas líneas si se decide hacerlo:

| Falla | Causa en el código | Corrección posible |
|---|---|---|
| Llamar a otro paciente borra la consulta en curso | `TriageServlet.llamar()` no revisa si ya hay un paciente en atención. | Si `SigouamStore.pacienteEnAtencion()` no es `null`, no llamar a nadie y desactivar el botón *Llamar siguiente paciente* mientras haya una consulta abierta. |
| *Retirar consulta* la elimina | `HistorialServlet` guarda la consulta retirada en la sesión (`consultaReevaluar`), pero ninguna vista la lee. | Mostrar en `Historial.jsp` la consulta guardada en `consultaReevaluar`, o devolverla al Consultorio para reevaluarla. |
