<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ page import="mx.edu.utez.int_nelida.SigouamStore" %>
<%@ page import="mx.edu.utez.int_nelida.Adicionales.*" %>
<%-- Preparación de datos de triage --%>
<%
    SigouamStore.inicializar(application);
    ColaPrioridad cola = SigouamStore.colaTriage(application);
    Paciente[] espera = cola.aArreglo();
    Paciente enAtencion = SigouamStore.pacienteEnAtencion(application);
    int total = cola.tamanio();
    int altas = cola.contarPorPrioridad(1);
    long promedio = cola.esperaPromedioMinutos();

    String editId = request.getParameter("edit");
    Paciente editando = null;
    if (editId != null) {
        try {
            editando = cola.buscarPorId(Integer.parseInt(editId));
        } catch (Exception ignored) {
        }
    }

    String errorTriage = (String) session.getAttribute("errorTriage");
    session.removeAttribute("errorTriage");
    String errorLlamarTriage = (String) session.getAttribute("errorLlamarTriage");
    session.removeAttribute("errorLlamarTriage");
%>

<main class="contenedor">
    <%-- Encabezado de la sección --%>
    <div class="titulo-seccion">
        <div>
            <small class="verde">● Servicio operativo <span style="color:#64748b; font-weight:normal;">· Ingreso y priorización clínica</span></small>
            <h2>Triage y Recepción</h2>
        </div>
        <span class="pill-info"><%= total %> pacientes en espera</span>
    </div>

    <div class="columnas">
        <%-- Columna izquierda: formulario de registro o edición --%>
        <section class="tarjeta col-izq">
            <h3><%= editando != null ? "Editar paciente #" + editando.getId() : "Registrar nueva llegada" %></h3>
            <small>Datos iniciales para valoración</small>

            <form method="post" action="triage" id="formTriage" novalidate>
                <input type="hidden" name="accion" value="<%= editando != null ? "actualizar" : "registrar" %>">
                <% if (editando != null) { %>
                    <input type="hidden" name="id" value="<%= editando.getId() %>">
                <% } %>

                <label for="inputNombreTriage"><strong>Nombre del paciente</strong></label>
                <input type="text" name="nombre" id="inputNombreTriage" maxlength="120" required
                       value="<%= editando != null ? SigouamStore.escHtml(editando.getNombre_o_curp()) : "" %>"
                       placeholder="Nombre completo del paciente">

                <div class="fila-space gap">
                    <div style="flex: 1;">
                        <label for="inputEdadTriage">Edad</label>
                        <input type="number" name="edad" id="inputEdadTriage" min="1" max="120" step="1" required
                               value="<%= editando != null ? editando.getEdad() : "" %>"
                               placeholder="Años">
                    </div>
                    <div style="flex: 1;">
                        <label for="selectGeneroTriage">Género</label>
                        <select name="genero" id="selectGeneroTriage" required>
                            <option value="">Seleccionar</option>
                            <option value="Femenino" <%= editando != null && "Femenino".equals(editando.getGenero()) ? "selected" : "" %>>Femenino</option>
                            <option value="Masculino" <%= editando != null && "Masculino".equals(editando.getGenero()) ? "selected" : "" %>>Masculino</option>
                            <option value="Otro" <%= editando != null && "Otro".equals(editando.getGenero()) ? "selected" : "" %>>Otro</option>
                        </select>
                    </div>
                </div>

                <label for="inputMotivoTriage">Motivo de consulta</label>
                <textarea name="motivo" id="inputMotivoTriage" rows="3" required placeholder="Describe brevemente el motivo"><%= editando != null ? SigouamStore.escHtml(editando.getMotivo()) : "" %></textarea>

                <div class="fila-space" style="margin-top: 12px;">
                    <label style="margin:0;">Prioridad de triage</label>
                    <small style="color:#94a3b8; font-size:11px;">1 Alta · 2 Media · 3 Baja</small>
                </div>

                <%
                    int prio = editando != null ? editando.getPrioridad() : 2;
                %>
                <div class="selector-prioridad">
                    <label class="opcion-triage">
                        <input type="radio" name="prioridad" value="1" <%= prio == 1 ? "checked" : "" %>>
                        <span class="tag alta">● Alta</span>
                    </label>
                    <label class="opcion-triage">
                        <input type="radio" name="prioridad" value="2" <%= prio == 2 ? "checked" : "" %>>
                        <span class="tag media">● Media</span>
                    </label>
                    <label class="opcion-triage">
                        <input type="radio" name="prioridad" value="3" <%= prio == 3 ? "checked" : "" %>>
                        <span class="tag baja">● Baja</span>
                    </label>
                </div>

                <div class="fila-botones">
                    <% if (editando != null) { %>
                        <a href="index.jsp?vista=triage" id="cancelarEdicionTriage" class="btn-outline" style="text-decoration:none;padding:10px 14px;">Cancelar</a>
                        <button type="submit" class="btn-azul">💾 Guardar cambios</button>
                    <% } else { %>
                        <button type="submit" class="btn-azul" style="width: 100%; padding: 12px;">+ Registrar paciente</button>
                    <% } %>
                </div>
                <div id="mensajeTriage" class="<%= errorTriage != null ? "mensaje-error" : "" %>" style="display:<%= errorTriage != null ? "block" : "none" %>; margin-top:12px; margin-bottom:0;">
                    <%= errorTriage != null ? SigouamStore.escHtml(errorTriage) : "" %>
                </div>
            </form>
        </section>

        <%-- Columna derecha: lista de espera --%>
        <section class="tarjeta col-der">
            <div class="fila-space">
                <div>
                    <h3>Pacientes en espera</h3>
                    <small>Ordenados por prioridad clínica y tiempo de espera</small>
                </div>
                <span class="circulo-azul"><%= total %></span>
            </div>

            <div class="banner-paciente" style="justify-content: space-around;">
                <div>
                    <strong style="font-size: 18px;"><%= total %></strong> <small>personas en espera</small>
                </div>
                <div style="border-left: 1px solid #cbd5e1; border-right: 1px solid #cbd5e1; padding: 0 30px;">
                    <strong style="font-size: 18px; color: #dc2626;"><%= altas %></strong> <small>prioridad alta</small>
                </div>
                <div>
                    <strong style="font-size: 18px;"><%= promedio %> min</strong> <small>espera promedio</small>
                </div>
            </div>

            <div class="fila-tabla encabezado-tabla">
                <span style="width: 30%;">PRIORIDAD Y PACIENTE</span>
                <span style="width: 30%;">MOTIVO</span>
                <span style="width: 12%; text-align: center;">LLEGADA</span>
                <span style="width: 12%; text-align: right;">ESPERA</span>
                <span style="width: 16%; text-align: right;">ACCIONES</span>
            </div>

            <div class="lista-pacientes">
                <% if (total == 0) { %>
                    <div class="dato-box" style="margin-top:12px;">No hay pacientes en la cola de triage.</div>
                <% } %>
                <%
                    for (int i = 0; i < espera.length; i++) {
                        Paciente p = espera[i];
                        boolean primero = i == 0;
                %>
                    <div class="paciente <%= primero ? "seleccionado" : "" %> fila-tabla">
                        <div style="width: 30%; display: flex; align-items: center; gap: 10px;">
                            <div class="avatar <%= primero ? "azul" : "" %>"><%= SigouamStore.escHtml(p.getIniciales()) %></div>
                            <div>
                                <strong>#<%= p.getId() %> <%= SigouamStore.escHtml(p.getNombre_o_curp()) %></strong><br>
                                <span class="tag <%= p.getPrioridadClase() %>">● <%= p.getPrioridadTexto() %></span>
                            </div>
                        </div>
                        <span style="width: 30%; font-size: 13px;"><%= SigouamStore.escHtml(p.getMotivo()) %></span>
                        <span style="width: 12%; text-align: center; color: #64748b;"><%= p.getHoraLlegadaTexto() %></span>
                        <strong style="width: 12%; text-align: right; <%= p.getPrioridad() == 1 ? "color:#dc2626;" : "" %>"><%= p.getMinutosEspera() %> min</strong>
                        <div style="width: 16%; text-align: right;">
                            <a class="btn-mini" href="index.jsp?vista=triage&edit=<%= p.getId() %>" title="Editar">✏️</a>
                            <form method="post" action="triage" class="formEliminarTriage" style="display:inline;">
                                <input type="hidden" name="accion" value="eliminar">
                                <input type="hidden" name="id" value="<%= p.getId() %>">
                                <button type="submit" class="btn-mini rojo" title="Eliminar">🗑</button>
                            </form>
                        </div>
                    </div>
                <% } %>
            </div>

            <form method="post" action="triage" id="formLlamarSiguiente" class="fila-space" style="margin-top: 20px; align-items: flex-end;">
                <input type="hidden" name="accion" value="llamar">
                <div style="width: 30%;">
                    <label>Consultorio asignado</label>
                    <select name="consultorio">
                        <option>Consultorio 01</option>
                        <option selected>Consultorio 02</option>
                        <option>Consultorio 03</option>
                    </select>
                </div>
                <button type="submit" id="btnLlamarSiguiente" class="btn-azul" style="padding: 10px 20px;" <%= total == 0 ? "disabled" : "" %>>
                    Llamar siguiente paciente
                </button>
            </form>

            <div id="mensajeLlamarTriage" class="<%= errorLlamarTriage != null ? "mensaje-error" : "" %>" style="display:<%= errorLlamarTriage != null ? "block" : "none" %>; margin-top:12px; margin-bottom:0;">
                <%= errorLlamarTriage != null ? SigouamStore.escHtml(errorLlamarTriage) : "" %>
            </div>
        </section>
    </div>
</main>
