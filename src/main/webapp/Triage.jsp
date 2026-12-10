<%@ page contentType="text/html;charset=UTF-8" language="java" %><%-- Página HTML en UTF-8 escrita con Java --%>
<%@ page import="mx.edu.utez.int_nelida.SigouamStore" %><%-- Importa el almacén de datos en memoria --%>
<%@ page import="mx.edu.utez.int_nelida.Adicionales.*" %><%-- Importa modelos y estructuras propias --%>
<%-- Preparación de datos de triage --%>
<% // Bloque Java que prepara los datos
    SigouamStore.inicializar(application); // Asegura que las estructuras existan
    ColaPrioridad cola = SigouamStore.colaTriage(application); // Cola de prioridad de triage
    Paciente[] espera = cola.aArreglo(); // Pacientes en orden de atención
    Paciente enAtencion = SigouamStore.pacienteEnAtencion(application); // Paciente en consulta (o null)
    int total = cola.tamanio(); // Total de pacientes en espera
    int altas = cola.contarPorPrioridad(1); // Pacientes con prioridad alta
    long promedio = cola.esperaPromedioMinutos(); // Minutos de espera promedio

    String editId = request.getParameter("edit"); // Id del paciente a editar (si viene en la URL)
    Paciente editando = null; // Paciente que se está editando
    if (editId != null) { // Si se pidió editar
        try { // Intenta buscarlo
            editando = cola.buscarPorId(Integer.parseInt(editId)); // Busca al paciente por id
        } catch (Exception ignored) { // Si el id no es válido no edita
        }
    }

    String errorTriage = (String) session.getAttribute("errorTriage"); // Error al registrar o editar
    session.removeAttribute("errorTriage"); // Lo borra para que no se repita
    String errorLlamarTriage = (String) session.getAttribute("errorLlamarTriage"); // Error al llamar paciente
    session.removeAttribute("errorLlamarTriage"); // Lo borra para que no se repita
%><%-- Fin del bloque Java --%>

<main class="contenedor"><%-- Contenedor principal de la vista --%>
    <%-- Encabezado de la sección --%>
    <div class="titulo-seccion"><%-- Encabezado de la sección --%>
        <div><%-- Bloque de títulos --%>
            <small class="verde">● Servicio operativo <span style="color:#64748b; font-weight:normal;">· Ingreso y priorización clínica</span></small><%-- Estado del servicio --%>
            <h2>Triage y Recepción</h2><%-- Título de la vista --%>
        </div><%-- Fin del bloque de títulos --%>
        <span class="pill-info"><%= total %> pacientes en espera</span><%-- Total de pacientes en espera --%>
    </div><%-- Fin del encabezado --%>

    <div class="columnas"><%-- Contenedor de dos columnas --%>
        <%-- Columna izquierda: formulario de registro o edición --%>
        <section class="tarjeta col-izq"><%-- Columna izquierda --%>
            <h3><%= editando != null ? "Editar paciente #" + editando.getId() : "Registrar nueva llegada" %></h3><%-- Título: editar o registrar --%>
            <small>Datos iniciales para valoración</small><%-- Descripción --%>

            <form method="post" action="triage" id="formTriage" novalidate><%-- Formulario de registro (lo valida el JavaScript) --%>
                <input type="hidden" name="accion" value="<%= editando != null ? "actualizar" : "registrar" %>"><%-- Acción: actualizar si edita, registrar si es nuevo --%>
                <% if (editando != null) { %><%-- Si se está editando --%>
                    <input type="hidden" name="id" value="<%= editando.getId() %>"><%-- Id del paciente editado --%>
                <% } %><%-- Fin del if --%>

                <label for="inputNombreTriage"><strong>Nombre del paciente</strong></label><%-- Etiqueta del nombre --%>
                <input type="text" name="nombre" id="inputNombreTriage" maxlength="120" required<%-- Campo del nombre (máximo 120 caracteres) --%>
                       value="<%= editando != null ? SigouamStore.escHtml(editando.getNombre_o_curp()) : "" %>"<%-- Nombre actual si se está editando --%>
                       placeholder="Nombre completo del paciente"><%-- Texto de ayuda --%>

                <div class="fila-space gap"><%-- Fila de edad y género --%>
                    <div style="flex: 1;"><%-- Columna de la edad --%>
                        <label for="inputEdadTriage">Edad</label><%-- Etiqueta de la edad --%>
                        <input type="number" name="edad" id="inputEdadTriage" min="1" max="120" step="1" required<%-- Campo de la edad (1 a 120) --%>
                               value="<%= editando != null ? editando.getEdad() : "" %>"<%-- Edad actual si se está editando --%>
                               placeholder="Años"><%-- Texto de ayuda --%>
                    </div><%-- Fin de la columna --%>
                    <div style="flex: 1;"><%-- Columna del género --%>
                        <label for="selectGeneroTriage">Género</label><%-- Etiqueta del género --%>
                        <select name="genero" id="selectGeneroTriage" required><%-- Lista de géneros --%>
                            <option value="">Seleccionar</option><%-- Opción vacía --%>
                            <option value="Femenino" <%= editando != null && "Femenino".equals(editando.getGenero()) ? "selected" : "" %>>Femenino</option><%-- Femenino (seleccionado si corresponde) --%>
                            <option value="Masculino" <%= editando != null && "Masculino".equals(editando.getGenero()) ? "selected" : "" %>>Masculino</option><%-- Masculino (seleccionado si corresponde) --%>
                            <option value="Otro" <%= editando != null && "Otro".equals(editando.getGenero()) ? "selected" : "" %>>Otro</option><%-- Otro (seleccionado si corresponde) --%>
                        </select><%-- Fin de la lista --%>
                    </div><%-- Fin de la columna --%>
                </div><%-- Fin de la fila --%>

                <label for="inputMotivoTriage">Motivo de consulta</label><%-- Etiqueta del motivo --%>
                <textarea name="motivo" id="inputMotivoTriage" rows="3" required placeholder="Describe brevemente el motivo"><%= editando != null ? SigouamStore.escHtml(editando.getMotivo()) : "" %></textarea><%-- Campo del motivo (con el texto actual si edita) --%>

                <div class="fila-space" style="margin-top: 12px;"><%-- Fila del título de prioridad --%>
                    <label style="margin:0;">Prioridad de triage</label><%-- Etiqueta de la prioridad --%>
                    <small style="color:#94a3b8; font-size:11px;">1 Alta · 2 Media · 3 Baja</small><%-- Ayuda de los niveles --%>
                </div><%-- Fin de la fila --%>

                <% // Bloque Java
                    int prio = editando != null ? editando.getPrioridad() : 2; // Prioridad marcada: la del paciente o media
                %><%-- Fin del bloque Java --%>
                <div class="selector-prioridad"><%-- Selector de prioridad --%>
                    <label class="opcion-triage"><%-- Opción alta --%>
                        <input type="radio" name="prioridad" value="1" <%= prio == 1 ? "checked" : "" %>><%-- Radio de prioridad 1 --%>
                        <span class="tag alta">● Alta</span><%-- Etiqueta roja --%>
                    </label><%-- Fin de la opción --%>
                    <label class="opcion-triage"><%-- Opción media --%>
                        <input type="radio" name="prioridad" value="2" <%= prio == 2 ? "checked" : "" %>><%-- Radio de prioridad 2 --%>
                        <span class="tag media">● Media</span><%-- Etiqueta amarilla --%>
                    </label><%-- Fin de la opción --%>
                    <label class="opcion-triage"><%-- Opción baja --%>
                        <input type="radio" name="prioridad" value="3" <%= prio == 3 ? "checked" : "" %>><%-- Radio de prioridad 3 --%>
                        <span class="tag baja">● Baja</span><%-- Etiqueta verde --%>
                    </label><%-- Fin de la opción --%>
                </div><%-- Fin del selector --%>

                <div class="fila-botones"><%-- Fila de botones --%>
                    <% if (editando != null) { %><%-- Si se está editando --%>
                        <a href="index.jsp?vista=triage" id="cancelarEdicionTriage" class="btn-outline" style="text-decoration:none;padding:10px 14px;">Cancelar</a><%-- Botón para cancelar la edición --%>
                        <button type="submit" class="btn-azul">💾 Guardar cambios</button><%-- Botón para guardar cambios --%>
                    <% } else { %><%-- Si es un registro nuevo --%>
                        <button type="submit" class="btn-azul" style="width: 100%; padding: 12px;">+ Registrar paciente</button><%-- Botón para registrar --%>
                    <% } %><%-- Fin del if --%>
                </div><%-- Fin de la fila --%>
                <div id="mensajeTriage" class="<%= errorTriage != null ? "mensaje-error" : "" %>" style="display:<%= errorTriage != null ? "block" : "none" %>; margin-top:12px; margin-bottom:0;"><%-- Mensaje de error (visible solo si hay error) --%>
                    <%= errorTriage != null ? SigouamStore.escHtml(errorTriage) : "" %><%-- Texto del error escapado --%>
                </div><%-- Fin del mensaje --%>
            </form><%-- Fin del formulario --%>
        </section><%-- Fin de la columna izquierda --%>

        <%-- Columna derecha: lista de espera --%>
        <section class="tarjeta col-der"><%-- Columna derecha --%>
            <div class="fila-space"><%-- Fila del título --%>
                <div><%-- Bloque de títulos --%>
                    <h3>Pacientes en espera</h3><%-- Título de la tarjeta --%>
                    <small>Ordenados por prioridad clínica y tiempo de espera</small><%-- Descripción --%>
                </div><%-- Fin del bloque de títulos --%>
                <span class="circulo-azul"><%= total %></span><%-- Total en círculo azul --%>
            </div><%-- Fin de la fila --%>

            <div class="banner-paciente" style="justify-content: space-around;"><%-- Banner de estadísticas --%>
                <div><%-- Bloque del total --%>
                    <strong style="font-size: 18px;"><%= total %></strong> <small>personas en espera</small><%-- Personas en espera --%>
                </div><%-- Fin del bloque --%>
                <div style="border-left: 1px solid #cbd5e1; border-right: 1px solid #cbd5e1; padding: 0 30px;"><%-- Bloque de prioridad alta (con bordes) --%>
                    <strong style="font-size: 18px; color: #dc2626;"><%= altas %></strong> <small>prioridad alta</small><%-- Pacientes de prioridad alta --%>
                </div><%-- Fin del bloque --%>
                <div><%-- Bloque del promedio --%>
                    <strong style="font-size: 18px;"><%= promedio %> min</strong> <small>espera promedio</small><%-- Espera promedio en minutos --%>
                </div><%-- Fin del bloque --%>
            </div><%-- Fin del banner --%>

            <div class="fila-tabla encabezado-tabla"><%-- Encabezado de la tabla --%>
                <span style="width: 30%;">PRIORIDAD Y PACIENTE</span><%-- Columna de paciente --%>
                <span style="width: 30%;">MOTIVO</span><%-- Columna de motivo --%>
                <span style="width: 12%; text-align: center;">LLEGADA</span><%-- Columna de hora de llegada --%>
                <span style="width: 12%; text-align: right;">ESPERA</span><%-- Columna de tiempo de espera --%>
                <span style="width: 16%; text-align: right;">ACCIONES</span><%-- Columna de acciones --%>
            </div><%-- Fin del encabezado --%>

            <div class="lista-pacientes"><%-- Lista de pacientes --%>
                <% if (total == 0) { %><%-- Si no hay pacientes --%>
                    <div class="dato-box" style="margin-top:12px;">No hay pacientes en la cola de triage.</div><%-- Aviso de cola vacía --%>
                <% } %><%-- Fin del if --%>
                <% // Bloque Java
                    for (int i = 0; i < espera.length; i++) { // Recorre los pacientes
                        Paciente p = espera[i]; // Paciente actual
                        boolean primero = i == 0; // true si es el siguiente en ser atendido
                %><%-- Fin del bloque Java --%>
                    <div class="paciente <%= primero ? "seleccionado" : "" %> fila-tabla"><%-- Fila del paciente (resalta el primero) --%>
                        <div style="width: 30%; display: flex; align-items: center; gap: 10px;"><%-- Columna de paciente --%>
                            <div class="avatar <%= primero ? "azul" : "" %>"><%= SigouamStore.escHtml(p.getIniciales()) %></div><%-- Iniciales del paciente --%>
                            <div><%-- Bloque de datos --%>
                                <strong>#<%= p.getId() %> <%= SigouamStore.escHtml(p.getNombre_o_curp()) %></strong><br><%-- Id y nombre --%>
                                <span class="tag <%= p.getPrioridadClase() %>">● <%= p.getPrioridadTexto() %></span><%-- Etiqueta de prioridad --%>
                            </div><%-- Fin del bloque de datos --%>
                        </div><%-- Fin de la columna --%>
                        <span style="width: 30%; font-size: 13px;"><%= SigouamStore.escHtml(p.getMotivo()) %></span><%-- Motivo de consulta --%>
                        <span style="width: 12%; text-align: center; color: #64748b;"><%= p.getHoraLlegadaTexto() %></span><%-- Hora de llegada --%>
                        <strong style="width: 12%; text-align: right; <%= p.getPrioridad() == 1 ? "color:#dc2626;" : "" %>"><%= p.getMinutosEspera() %> min</strong><%-- Tiempo de espera (rojo si es prioridad alta) --%>
                        <div style="width: 16%; text-align: right;"><%-- Columna de acciones --%>
                            <a class="btn-mini" href="index.jsp?vista=triage&edit=<%= p.getId() %>" title="Editar">✏️</a><%-- Botón para editar --%>
                            <form method="post" action="triage" class="formEliminarTriage" style="display:inline;"><%-- Formulario para eliminar --%>
                                <input type="hidden" name="accion" value="eliminar"><%-- Acción eliminar --%>
                                <input type="hidden" name="id" value="<%= p.getId() %>"><%-- Id del paciente --%>
                                <button type="submit" class="btn-mini rojo" title="Eliminar">🗑</button><%-- Botón para eliminar --%>
                            </form><%-- Fin del formulario --%>
                        </div><%-- Fin de la columna --%>
                    </div><%-- Fin de la fila --%>
                <% } %><%-- Fin del for --%>
            </div><%-- Fin de la lista --%>

            <form method="post" action="triage" id="formLlamarSiguiente" class="fila-space" style="margin-top: 20px; align-items: flex-end;"><%-- Formulario para llamar al siguiente paciente --%>
                <input type="hidden" name="accion" value="llamar"><%-- Acción llamar --%>
                <div style="width: 30%;"><%-- Columna del consultorio --%>
                    <label>Consultorio asignado</label><%-- Etiqueta del consultorio --%>
                    <select name="consultorio"><%-- Lista de consultorios --%>
                        <option>Consultorio 01</option><%-- Consultorio 01 --%>
                        <option selected>Consultorio 02</option><%-- Consultorio 02 (por defecto) --%>
                        <option>Consultorio 03</option><%-- Consultorio 03 --%>
                    </select><%-- Fin de la lista --%>
                </div><%-- Fin de la columna --%>
                <button type="submit" id="btnLlamarSiguiente" class="btn-azul" style="padding: 10px 20px;" <%= total == 0 ? "disabled" : "" %>><%-- Botón (deshabilitado si no hay pacientes) --%>
                    Llamar siguiente paciente<%-- Texto del botón --%>
                </button><%-- Fin del botón --%>
            </form><%-- Fin del formulario --%>

            <div id="mensajeLlamarTriage" class="<%= errorLlamarTriage != null ? "mensaje-error" : "" %>" style="display:<%= errorLlamarTriage != null ? "block" : "none" %>; margin-top:12px; margin-bottom:0;"><%-- Mensaje de error al llamar (visible solo si hay error) --%>
                <%= errorLlamarTriage != null ? SigouamStore.escHtml(errorLlamarTriage) : "" %><%-- Texto del error escapado --%>
            </div><%-- Fin del mensaje --%>
        </section><%-- Fin de la columna derecha --%>
    </div><%-- Fin de las columnas --%>
</main><%-- Fin del contenedor principal --%>
