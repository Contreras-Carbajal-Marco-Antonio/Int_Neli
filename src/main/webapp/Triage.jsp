<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ page import="mx.edu.utez.int_nelida.SigouamStore" %>
<%@ page import="mx.edu.utez.int_nelida.Adicionales.*" %>
<%
    SigouamStore.inicializar(application);
    ColaPrioridad cola = SigouamStore.colaTriage(application);
    Paciente[] espera = cola.aArreglo();
    int total = cola.tamanio();
    int altas = cola.contarPorPrioridad(1);
    long promedio = cola.esperaPromedioMinutos();

    String editId = request.getParameter("edit");
    Paciente editando = null;
    if (editId != null) {
        try {
            editando = cola.buscarPorId(Integer.parseInt(editId));
        } catch (Exception ignored) {}
    }
%>

<main class="contenedor">

    <div class="titulo-seccion">
        <div>
            <small class="verde">● Servicio operativo <span style="color:#64748b; font-weight:normal;">· Ingreso y priorización clínica</span></small>
            <h2>Triage y Recepción</h2>
        </div>
        <span class="pill-info"><%= total %> pacientes en espera</span>
    </div>

    <div class="columnas">

        <section class="tarjeta col-izq">
            <h3><%= editando != null ? "Editar paciente #" + editando.getId() : "Registrar nueva llegada" %></h3>
            <small>Datos iniciales para valoración</small>

            <form method="post" action="triage">
                <input type="hidden" name="accion" value="<%= editando != null ? "actualizar" : "registrar" %>">
                <% if (editando != null) { %>
                    <input type="hidden" name="id" value="<%= editando.getId() %>">
                <% } %>

                <label><strong>Nombre o CURP</strong></label>
                <input type="text" name="nombre" required
                       value="<%= editando != null ? editando.getNombre_o_curp() : "" %>"
                       placeholder="Buscar o capturar paciente">

                <div class="fila-space gap">
                    <div style="flex: 1;">
                        <label>Edad</label>
                        <input type="number" name="edad" min="0" required
                               value="<%= editando != null ? editando.getEdad() : "" %>"
                               placeholder="Años">
                    </div>
                    <div style="flex: 1;">
                        <label>Género</label>
                        <select name="genero" required>
                            <option value="">Seleccionar</option>
                            <option value="Femenino" <%= editando != null && "Femenino".equals(editando.getGenero()) ? "selected" : "" %>>Femenino</option>
                            <option value="Masculino" <%= editando != null && "Masculino".equals(editando.getGenero()) ? "selected" : "" %>>Masculino</option>
                            <option value="Otro" <%= editando != null && "Otro".equals(editando.getGenero()) ? "selected" : "" %>>Otro</option>
                        </select>
                    </div>
                </div>

                <label>Motivo de consulta</label>
                <textarea name="motivo" rows="3" required placeholder="Describe brevemente el motivo"><%= editando != null ? editando.getMotivo() : "" %></textarea>

                <div class="fila-space" style="margin-top: 12px;">
                    <label style="margin:0;">Prioridad de triage</label>
                    <small style="color:#94a3b8; font-size:11px;">1 Alta · 2 Media · 3 Baja</small>
                </div>

                <%
                    int prio = editando != null ? editando.getPrioridad() : 2;
                %>
                <div class="selector-prioridad">
                    <label class="opcion-triage <%= prio == 1 ? "activa" : "" %>">
                        <input type="radio" name="prioridad" value="1" <%= prio == 1 ? "checked" : "" %>>
                        <span class="tag alta">● Alta</span>
                    </label>
                    <label class="opcion-triage <%= prio == 2 ? "activa" : "" %>">
                        <input type="radio" name="prioridad" value="2" <%= prio == 2 ? "checked" : "" %>>
                        <span class="tag media">● Media</span>
                    </label>
                    <label class="opcion-triage <%= prio == 3 ? "activa" : "" %>">
                        <input type="radio" name="prioridad" value="3" <%= prio == 3 ? "checked" : "" %>>
                        <span class="tag baja">● Baja</span>
                    </label>
                </div>

                <div class="dato-box" style="margin: 15px 0; font-size: 12px; color: #475569;">
                    Se inserta en la cola con prioridad (E1). Mismo nivel = orden de llegada.
                </div>

                <div class="fila-botones">
                    <% if (editando != null) { %>
                        <a href="index.jsp?vista=triage" class="btn-outline" style="text-decoration:none;padding:10px 14px;">Cancelar</a>
                        <button type="submit" class="btn-azul">💾 Guardar cambios</button>
                    <% } else { %>
                        <button type="submit" class="btn-azul" style="width: 100%; padding: 12px;">+ Registrar paciente</button>
                    <% } %>
                </div>
            </form>
        </section>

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
                <% for (int i = 0; i < espera.length; i++) {
                    Paciente p = espera[i];
                    boolean primero = i == 0;
                %>
                <div class="paciente <%= primero ? "seleccionado" : "" %> fila-tabla">
                    <div style="width: 30%; display: flex; align-items: center; gap: 10px;">
                        <div class="avatar <%= primero ? "azul" : "" %>"><%= p.getIniciales() %></div>
                        <div>
                            <strong>#<%= p.getId() %> <%= p.getNombre_o_curp() %></strong><br>
                            <span class="tag <%= p.getPrioridadClase() %>">● <%= p.getPrioridadTexto() %></span>
                        </div>
                    </div>
                    <span style="width: 30%; font-size: 13px;"><%= p.getMotivo() %></span>
                    <span style="width: 12%; text-align: center; color: #64748b;"><%= p.getHoraLlegadaTexto() %></span>
                    <strong style="width: 12%; text-align: right; <%= p.getPrioridad() == 1 ? "color:#dc2626;" : "" %>"><%= p.getMinutosEspera() %> min</strong>
                    <div style="width: 16%; text-align: right;">
                        <a class="btn-mini" href="index.jsp?vista=triage&edit=<%= p.getId() %>" title="Editar">✏️</a>
                        <form method="post" action="triage" style="display:inline;">
                            <input type="hidden" name="accion" value="eliminar">
                            <input type="hidden" name="id" value="<%= p.getId() %>">
                            <button type="submit" class="btn-mini rojo" title="Eliminar" onclick="return confirm('¿Eliminar paciente de la cola?');">🗑</button>
                        </form>
                    </div>
                </div>
                <% } %>
            </div>

            <form method="post" action="triage" class="fila-space" style="margin-top: 20px; align-items: flex-end;">
                <input type="hidden" name="accion" value="llamar">
                <div style="width: 30%;">
                    <label>Consultorio asignado</label>
                    <select name="consultorio">
                        <option>Consultorio 01</option>
                        <option selected>Consultorio 02</option>
                        <option>Consultorio 03</option>
                    </select>
                </div>
                <button type="submit" class="btn-azul" style="padding: 10px 20px;" <%= total == 0 ? "disabled" : "" %>>
                    🔔 Llamar siguiente paciente
                </button>
            </form>
        </section>
    </div>
</main>
