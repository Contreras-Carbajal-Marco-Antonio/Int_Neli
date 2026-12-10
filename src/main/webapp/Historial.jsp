<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ page import="mx.edu.utez.int_nelida.SigouamStore" %>
<%@ page import="mx.edu.utez.int_nelida.Adicionales.*" %>
<%-- Preparación de datos del historial --%>
<%
    SigouamStore.inicializar(application);
    Pila<Consulta> historial = SigouamStore.historial(application);
    Consulta[] consultas = historial.aArreglo(new Consulta[0]);
    Consulta tope = historial.isEmpty() ? null : historial.peek();
%>

<main class="contenedor">
    <%-- Encabezado de la sección --%>
    <div class="titulo-seccion">
        <div>
            <small class="verde">● Servicio operativo</small>
            <h2>Historial de consultas del día</h2>
        </div>
        <span class="pill-info"><%= historial.tamanio() %> consultas</span>
    </div>

    <div class="columnas">
        <%-- Columna izquierda: tope de la pila --%>
        <section class="tarjeta col-izq">
            <div class="fila-space">
                <div>
                    <h3>Tope del historial</h3>
                    <small>Consulta más reciente</small>
                </div>
            </div>

            <% if (tope == null) { %>
                <div class="dato-box" style="margin-top:12px;">El historial está vacío. Finaliza una consulta en Consultorio.</div>
            <%
                } else {
                    Paciente p = tope.getPaciente();
            %>
                <div class="banner-paciente" style="margin-top:12px; justify-content:flex-start; gap:12px;">
                    <div class="avatar azul grande"><%= SigouamStore.escHtml(p != null ? p.getIniciales() : "??") %></div>
                    <div>
                        <strong><%= SigouamStore.escHtml(tope.getResumen()) %></strong><br>
                        <small><%= SigouamStore.escHtml(tope.getDiagnosticoResumen()) %></small>
                    </div>
                </div>
                <div class="dato-box">
                    <strong>Síntomas:</strong> <%= SigouamStore.escHtml(tope.getSintomas() != null ? tope.getSintomas() : "—") %><br>
                    <strong>Signos:</strong> <%= SigouamStore.escHtml(tope.getSignosVitales() != null ? tope.getSignosVitales() : "—") %><br>
                    <strong>Acciones:</strong> <%= tope.getAcciones() != null ? tope.getAcciones().tamanio() : 0 %>
                </div>
            <% } %>

            <div id="mensajeHistorial" style="display:none; margin-top:12px; margin-bottom:0;"></div>

            <form method="post" action="historial" id="formRetirarHistorial" style="margin-top:15px;">
                <input type="hidden" name="accion" value="pop">
                <button type="submit" class="btn-outline" <%= historial.isEmpty() ? "disabled" : "" %>>
                    Retirar consulta
                </button>
            </form>
        </section>

        <%-- Columna derecha: pila completa --%>
        <section class="tarjeta col-der">
            <h3>Pacientes atendidos</h3>

            <div class="lista-pacientes" style="margin-top:12px;">
                <% if (consultas.length == 0) { %>
                    <div class="dato-box">Sin consultas registradas hoy.</div>
                <% } %>
                <%
                    for (int i = 0; i < consultas.length; i++) {
                        Consulta c = consultas[i];
                        Paciente p = c.getPaciente();
                %>
                    <div class="paciente <%= i == 0 ? "seleccionado" : "" %>">
                        <div class="avatar <%= i == 0 ? "azul" : "" %>"><%= i == 0 ? "TOP" : String.format("%02d", i + 1) %></div>
                        <div class="info">
                            <strong>#<%= c.getId() %> <%= SigouamStore.escHtml(p != null ? p.getNombre_o_curp() : "—") %></strong>
                            <p>
                                <%= SigouamStore.escHtml(c.getDiagnosticoResumen()) %>
                                · Fin <%= c.getHoraFinTexto() %>
                                · <%= c.getAcciones() != null ? c.getAcciones().tamanio() : 0 %> acciones
                            </p>
                        </div>
                        <% if (p != null) { %>
                            <span class="tag <%= p.getPrioridadClase() %>"><%= p.getPrioridadTexto() %></span>
                        <% } %>
                    </div>
                <% } %>
            </div>
        </section>
    </div>
</main>
