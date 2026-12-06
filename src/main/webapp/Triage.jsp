<%@ page contentType="text/html;charset=UTF-8" language="java" %><%-- Página HTML en UTF-8 escrita con Java --%>
<%@ page import="mx.edu.utez.int_nelida.SigouamStore" %><%-- Importa el almacén de datos en memoria --%>
<%@ page import="mx.edu.utez.int_nelida.Adicionales.*" %><%-- Importa modelos y estructuras propias --%>
<% // Bloque Java que prepara los datos de la página
    SigouamStore.inicializar(application); // Asegura que las estructuras existan
    ColaPrioridad cola = SigouamStore.colaTriage(application); // Obtiene la cola de triage
    Paciente[] espera = cola.aArreglo(); // Pacientes en orden de atención
    int total = cola.tamanio(); // Total de pacientes en espera
    int altas = cola.contarPorPrioridad(1); // Cuántos tienen prioridad alta
    long promedio = cola.esperaPromedioMinutos(); // Espera promedio en minutos

    String editId = request.getParameter("edit"); // Id del paciente a editar (si viene en la URL)
    Paciente editando = null; // Paciente en edición (null = modo registro)
    if (editId != null) { // Si se pidió editar
        try { // Intenta convertir el id
            editando = cola.buscarPorId(Integer.parseInt(editId)); // Busca al paciente en la cola
        } catch (Exception ignored) {} // Si el id no es válido, se ignora
    }
%><%-- Fin del bloque Java --%>

<main class="contenedor"><%-- Contenedor principal de la vista --%>

    <div class="titulo-seccion"><%-- Encabezado de la sección --%>
        <div><%-- Bloque de títulos --%>
            <small class="verde">● Servicio operativo <span style="color:#64748b; font-weight:normal;">· Ingreso y priorización clínica</span></small><%-- Estado del servicio --%>
            <h2>Triage y Recepción</h2><%-- Título de la vista --%>
        </div><%-- Fin del bloque de títulos --%>
        <span class="pill-info"><%= total %> pacientes en espera</span><%-- Total en espera --%>
    </div><%-- Fin del encabezado --%>

    <div class="columnas"><%-- Contenedor de dos columnas --%>

        <section class="tarjeta col-izq"><%-- Columna izquierda: formulario --%>
            <h3><%= editando != null ? "Editar paciente #" + editando.getId() : "Registrar nueva llegada" %></h3><%-- Título según modo editar/registrar --%>
            <small>Datos iniciales para valoración</small><%-- Descripción --%>

            <form method="post" action="triage"><%-- Formulario que envía a TriageServlet --%>
                <input type="hidden" name="accion" value="<%= editando != null ? "actualizar" : "registrar" %>"><%-- Acción según el modo --%>
                <% if (editando != null) { %><%-- Si se está editando --%>
                    <input type="hidden" name="id" value="<%= editando.getId() %>"><%-- Envía el id del paciente --%>
                <% } %><%-- Fin del if --%>

                <label><strong>Nombre o CURP</strong></label><%-- Etiqueta del nombre --%>
                <input type="text" name="nombre" required<%-- Campo obligatorio de nombre --%>
                       value="<%= editando != null ? editando.getNombre_o_curp() : "" %>"<%-- Precarga el nombre al editar --%>
                       placeholder="Buscar o capturar paciente"><%-- Texto de ayuda --%>

                <div class="fila-space gap"><%-- Fila con edad y género --%>
                    <div style="flex: 1;"><%-- Columna de edad --%>
                        <label>Edad</label><%-- Etiqueta de edad --%>
                        <input type="number" name="edad" min="0" required<%-- Campo numérico obligatorio --%>
                               value="<%= editando != null ? editando.getEdad() : "" %>"<%-- Precarga la edad al editar --%>
                               placeholder="Años"><%-- Texto de ayuda --%>
                    </div><%-- Fin de la columna de edad --%>
                    <div style="flex: 1;"><%-- Columna de género --%>
                        <label>Género</label><%-- Etiqueta de género --%>
                        <select name="genero" required><%-- Lista de géneros obligatoria --%>
                            <option value="">Seleccionar</option><%-- Opción vacía --%>
                            <option value="Femenino" <%= editando != null && "Femenino".equals(editando.getGenero()) ? "selected" : "" %>>Femenino</option><%-- Femenino (marcado si aplica) --%>
                            <option value="Masculino" <%= editando != null && "Masculino".equals(editando.getGenero()) ? "selected" : "" %>>Masculino</option><%-- Masculino (marcado si aplica) --%>
                            <option value="Otro" <%= editando != null && "Otro".equals(editando.getGenero()) ? "selected" : "" %>>Otro</option><%-- Otro (marcado si aplica) --%>
                        </select><%-- Fin de la lista --%>
                    </div><%-- Fin de la columna de género --%>
                </div><%-- Fin de la fila --%>

                <label>Motivo de consulta</label><%-- Etiqueta del motivo --%>
                <textarea name="motivo" rows="3" required placeholder="Describe brevemente el motivo"><%= editando != null ? editando.getMotivo() : "" %></textarea><%-- Área de texto del motivo (precargada al editar) --%>

                <div class="fila-space" style="margin-top: 12px;"><%-- Fila del título de prioridad --%>
                    <label style="margin:0;">Prioridad de triage</label><%-- Etiqueta de prioridad --%>
                    <small style="color:#94a3b8; font-size:11px;">1 Alta · 2 Media · 3 Baja</small><%-- Leyenda de niveles --%>
                </div><%-- Fin de la fila --%>

                <% // Bloque Java para la prioridad seleccionada
                    int prio = editando != null ? editando.getPrioridad() : 2; // Prioridad actual o Media por defecto
                %><%-- Fin del bloque Java --%>
                <div class="selector-prioridad"><%-- Opciones de prioridad --%>
                    <label class="opcion-triage"><%-- Opción Alta (el CSS la resalta si su radio está marcado) --%>
                        <input type="radio" name="prioridad" value="1" <%= prio == 1 ? "checked" : "" %>><%-- Radio de prioridad 1 --%>
                        <span class="tag alta">● Alta</span><%-- Etiqueta roja --%>
                    </label><%-- Fin de la opción Alta --%>
                    <label class="opcion-triage"><%-- Opción Media (el CSS la resalta si su radio está marcado) --%>
                        <input type="radio" name="prioridad" value="2" <%= prio == 2 ? "checked" : "" %>><%-- Radio de prioridad 2 --%>
                        <span class="tag media">● Media</span><%-- Etiqueta amarilla --%>
                    </label><%-- Fin de la opción Media --%>
                    <label class="opcion-triage"><%-- Opción Baja (el CSS la resalta si su radio está marcado) --%>
                        <input type="radio" name="prioridad" value="3" <%= prio == 3 ? "checked" : "" %>><%-- Radio de prioridad 3 --%>
                        <span class="tag baja">● Baja</span><%-- Etiqueta verde --%>
                    </label><%-- Fin de la opción Baja --%>
                </div><%-- Fin de las opciones --%>

                <div class="fila-botones"><%-- Fila de botones --%>
                    <% if (editando != null) { %><%-- Si se está editando --%>
                        <a href="index.jsp?vista=triage" class="btn-outline" style="text-decoration:none;padding:10px 14px;">Cancelar</a><%-- Cancela la edición --%>
                        <button type="submit" class="btn-azul">💾 Guardar cambios</button><%-- Guarda los cambios --%>
                    <% } else { %><%-- Si se está registrando --%>
                        <button type="submit" class="btn-azul" style="width: 100%; padding: 12px;">+ Registrar paciente</button><%-- Registra al paciente --%>
                    <% } %><%-- Fin del if/else --%>
                </div><%-- Fin de la fila de botones --%>
            </form><%-- Fin del formulario --%>
        </section><%-- Fin de la columna izquierda --%>

        <section class="tarjeta col-der"><%-- Columna derecha: lista de espera --%>
            <div class="fila-space"><%-- Fila del título --%>
                <div><%-- Bloque de títulos --%>
                    <h3>Pacientes en espera</h3><%-- Título de la tarjeta --%>
                    <small>Ordenados por prioridad clínica y tiempo de espera</small><%-- Descripción --%>
                </div><%-- Fin del bloque de títulos --%>
                <span class="circulo-azul"><%= total %></span><%-- Contador de pacientes --%>
            </div><%-- Fin de la fila del título --%>

            <div class="banner-paciente" style="justify-content: space-around;"><%-- Banner de estadísticas --%>
                <div><%-- Estadística: total --%>
                    <strong style="font-size: 18px;"><%= total %></strong> <small>personas en espera</small><%-- Total en espera --%>
                </div><%-- Fin de la estadística --%>
                <div style="border-left: 1px solid #cbd5e1; border-right: 1px solid #cbd5e1; padding: 0 30px;"><%-- Estadística: altas (con separadores) --%>
                    <strong style="font-size: 18px; color: #dc2626;"><%= altas %></strong> <small>prioridad alta</small><%-- Número de prioridad alta --%>
                </div><%-- Fin de la estadística --%>
                <div><%-- Estadística: promedio --%>
                    <strong style="font-size: 18px;"><%= promedio %> min</strong> <small>espera promedio</small><%-- Espera promedio --%>
                </div><%-- Fin de la estadística --%>
            </div><%-- Fin del banner --%>

            <div class="fila-tabla encabezado-tabla"><%-- Encabezados de la tabla --%>
                <span style="width: 30%;">PRIORIDAD Y PACIENTE</span><%-- Columna paciente --%>
                <span style="width: 30%;">MOTIVO</span><%-- Columna motivo --%>
                <span style="width: 12%; text-align: center;">LLEGADA</span><%-- Columna hora de llegada --%>
                <span style="width: 12%; text-align: right;">ESPERA</span><%-- Columna tiempo de espera --%>
                <span style="width: 16%; text-align: right;">ACCIONES</span><%-- Columna de botones --%>
            </div><%-- Fin de encabezados --%>

            <div class="lista-pacientes"><%-- Lista de pacientes --%>
                <% if (total == 0) { %><%-- Si la cola está vacía --%>
                    <div class="dato-box" style="margin-top:12px;">No hay pacientes en la cola de triage.</div><%-- Mensaje de vacío --%>
                <% } %><%-- Fin del if --%>
                <% for (int i = 0; i < espera.length; i++) { // Recorre cada paciente en espera
                    Paciente p = espera[i]; // Paciente actual
                    boolean primero = i == 0; // Indica si es el siguiente en ser atendido
                %><%-- Fin del bloque Java --%>
                <div class="paciente <%= primero ? "seleccionado" : "" %> fila-tabla"><%-- Fila del paciente; el primero se resalta --%>
                    <div style="width: 30%; display: flex; align-items: center; gap: 10px;"><%-- Celda de paciente --%>
                        <div class="avatar <%= primero ? "azul" : "" %>"><%= p.getIniciales() %></div><%-- Avatar con iniciales --%>
                        <div><%-- Bloque de nombre y prioridad --%>
                            <strong>#<%= p.getId() %> <%= p.getNombre_o_curp() %></strong><br><%-- Id y nombre --%>
                            <span class="tag <%= p.getPrioridadClase() %>">● <%= p.getPrioridadTexto() %></span><%-- Etiqueta de prioridad --%>
                        </div><%-- Fin del bloque --%>
                    </div><%-- Fin de la celda de paciente --%>
                    <span style="width: 30%; font-size: 13px;"><%= p.getMotivo() %></span><%-- Motivo de consulta --%>
                    <span style="width: 12%; text-align: center; color: #64748b;"><%= p.getHoraLlegadaTexto() %></span><%-- Hora de llegada --%>
                    <strong style="width: 12%; text-align: right; <%= p.getPrioridad() == 1 ? "color:#dc2626;" : "" %>"><%= p.getMinutosEspera() %> min</strong><%-- Minutos de espera (rojo si es alta) --%>
                    <div style="width: 16%; text-align: right;"><%-- Celda de acciones --%>
                        <a class="btn-mini" href="index.jsp?vista=triage&edit=<%= p.getId() %>" title="Editar">✏️</a><%-- Botón editar (recarga con ?edit=id) --%>
                        <form method="post" action="triage" style="display:inline;"><%-- Formulario para eliminar --%>
                            <input type="hidden" name="accion" value="eliminar"><%-- Acción: eliminar --%>
                            <input type="hidden" name="id" value="<%= p.getId() %>"><%-- Id del paciente --%>
                            <button type="submit" class="btn-mini rojo" title="Eliminar" onclick="return confirm('¿Eliminar paciente de la cola?');">🗑</button><%-- Botón eliminar con confirmación --%>
                        </form><%-- Fin del formulario --%>
                    </div><%-- Fin de la celda de acciones --%>
                </div><%-- Fin de la fila --%>
                <% } %><%-- Fin del for --%>
            </div><%-- Fin de la lista --%>

            <form method="post" action="triage" class="fila-space" style="margin-top: 20px; align-items: flex-end;"><%-- Formulario para llamar al siguiente --%>
                <input type="hidden" name="accion" value="llamar"><%-- Acción: llamar --%>
                <div style="width: 30%;"><%-- Bloque del consultorio --%>
                    <label>Consultorio asignado</label><%-- Etiqueta --%>
                    <select name="consultorio"><%-- Lista de consultorios --%>
                        <option>Consultorio 01</option><%-- Opción 01 --%>
                        <option selected>Consultorio 02</option><%-- Opción 02 (por defecto) --%>
                        <option>Consultorio 03</option><%-- Opción 03 --%>
                    </select><%-- Fin de la lista --%>
                </div><%-- Fin del bloque --%>
                <button type="submit" class="btn-azul" style="padding: 10px 20px;" <%= total == 0 ? "disabled" : "" %>><%-- Botón desactivado si no hay pacientes --%>
                    Llamar siguiente paciente<%-- Texto del botón --%>
                </button><%-- Fin del botón --%>
            </form><%-- Fin del formulario --%>
        </section><%-- Fin de la columna derecha --%>
    </div><%-- Fin de las columnas --%>
</main><%-- Fin del contenedor principal --%>
