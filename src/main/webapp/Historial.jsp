<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ page import="mx.edu.utez.int_nelida.SigouamStore" %>
<%@ page import="mx.edu.utez.int_nelida.Adicionales.*" %>
<%
    SigouamStore.inicializar(application);
    Pila<Consulta> historial = SigouamStore.historial(application);
    Consulta[] consultas = historial.aArreglo(new Consulta[0]); // tope primero
    Consulta tope = historial.isEmpty() ? null : historial.peek();
%>

<main class="contenedor">
    <div class="titulo-seccion">
        <div>
            <small class="verde">● Servicio operativo <span style="color:#64748b; font-weight:normal;">· Pila LIFO del día (E4)</span></small>
            <h2>Historial de consultas del día</h2>
        </div>
        <span class="pill-info"><%= historial.tamanio() %> consultas apiladas</span>
    </div>

    <div class="columnas">
        <section class="tarjeta col-izq">
            <div class="fila-space">
                <div>
                    <h3>Tope del historial (peek)</h3>
                    <small>Consulta más reciente sin retirarla</small>
                </div>
            </div>

            <% if (tope == null) { %>
                <div class="dato-box" style="margin-top:12px;">El historial está vacío. Finaliza una consulta en Consultorio.</div>
            <% } else {
                Paciente p = tope.getPaciente();
            %>
                <div class="banner-paciente" style="margin-top:12px;">
                    <div class="avatar azul grande"><%= p != null ? p.getIniciales() : "??" %></div>
                    <div>
                        <strong><%= tope.getResumen() %></strong><br>
                        <small><%= tope.getImpresionDiagnostica() != null ? tope.getImpresionDiagnostica() : "Sin impresión diagnóstica" %></small>
                    </div>
                </div>
                <div class="dato-box">
                    <strong>Síntomas:</strong> <%= tope.getSintomas() != null ? tope.getSintomas() : "—" %><br>
                    <strong>Signos:</strong> <%= tope.getSignosVitales() != null ? tope.getSignosVitales() : "—" %><br>
                    <strong>Acciones:</strong> <%= tope.getAcciones() != null ? tope.getAcciones().tamanio() : 0 %>
                </div>
            <% } %>

            <form method="post" action="historial" style="margin-top:15px;">
                <input type="hidden" name="accion" value="pop">
                <button type="submit" class="btn-outline" <%= historial.isEmpty() ? "disabled" : "" %>
                        onclick="return confirm('¿Retirar la consulta del tope para reevaluarla?');">
                    Retirar tope (pop)
                </button>
            </form>
        </section>

        <section class="tarjeta col-der">
            <h3>Pila completa (más reciente arriba)</h3>
            <small>push() al finalizar · LIFO</small>

            <div class="lista-pacientes" style="margin-top:12px;">
                <% if (consultas.length == 0) { %>
                    <div class="dato-box">Sin consultas registradas hoy.</div>
                <% } %>
                <% for (int i = 0; i < consultas.length; i++) {
                    Consulta c = consultas[i];
                    Paciente p = c.getPaciente();
                %>
                <div class="paciente <%= i == 0 ? "seleccionado" : "" %>">
                    <div class="avatar <%= i == 0 ? "azul" : "" %>"><%= i == 0 ? "TOP" : String.format("%02d", i + 1) %></div>
                    <div class="info">
                        <strong>#<%= c.getId() %> <%= p != null ? p.getNombre_o_curp() : "—" %></strong>
                        <p>
                            <%= c.getImpresionDiagnostica() != null && !c.getImpresionDiagnostica().isEmpty()
                                    ? c.getImpresionDiagnostica() : "Sin diagnóstico" %>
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
