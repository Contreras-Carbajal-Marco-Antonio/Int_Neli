<%@ page contentType="text/html;charset=UTF-8" language="java" %><%-- Página HTML en UTF-8 escrita con Java --%>
<%@ page import="mx.edu.utez.int_nelida.SigouamStore" %><%-- Importa el almacén de datos en memoria --%>
<%@ page import="mx.edu.utez.int_nelida.Adicionales.*" %><%-- Importa modelos y estructuras propias --%>
<%-- Preparación de datos del historial --%>
<% // Bloque Java que prepara los datos
    SigouamStore.inicializar(application); // Asegura que las estructuras existan
    Pila<Consulta> historial = SigouamStore.historial(application); // Pila de consultas terminadas
    Consulta[] consultas = historial.aArreglo(new Consulta[0]); // Consultas de la más reciente a la más antigua
    Consulta tope = historial.isEmpty() ? null : historial.peek(); // Consulta del tope (o null si está vacía)
%><%-- Fin del bloque Java --%>

<main class="contenedor"><%-- Contenedor principal de la vista --%>
    <%-- Encabezado de la sección --%>
    <div class="titulo-seccion"><%-- Encabezado de la sección --%>
        <div><%-- Bloque de títulos --%>
            <small class="verde">● Servicio operativo</small><%-- Estado del servicio --%>
            <h2>Historial de consultas del día</h2><%-- Título de la vista --%>
        </div><%-- Fin del bloque de títulos --%>
        <span class="pill-info"><%= historial.tamanio() %> consultas</span><%-- Total de consultas --%>
    </div><%-- Fin del encabezado --%>

    <div class="columnas"><%-- Contenedor de dos columnas --%>
        <%-- Columna izquierda: tope de la pila --%>
        <section class="tarjeta col-izq"><%-- Columna izquierda --%>
            <div class="fila-space"><%-- Fila del título --%>
                <div><%-- Bloque de títulos --%>
                    <h3>Tope del historial</h3><%-- Título de la tarjeta --%>
                    <small>Consulta más reciente</small><%-- Descripción --%>
                </div><%-- Fin del bloque de títulos --%>
            </div><%-- Fin de la fila --%>

            <% if (tope == null) { %><%-- Si el historial está vacío --%>
                <div class="dato-box" style="margin-top:12px;">El historial está vacío. Finaliza una consulta en Consultorio.</div><%-- Aviso de historial vacío --%>
            <% // Bloque Java
                } else { // Si hay consultas
                    Paciente p = tope.getPaciente(); // Paciente de la consulta del tope
            %><%-- Fin del bloque Java --%>
                <div class="banner-paciente" style="margin-top:12px; justify-content:flex-start; gap:12px;"><%-- Banner con el paciente --%>
                    <div class="avatar azul grande"><%= SigouamStore.escHtml(p != null ? p.getIniciales() : "??") %></div><%-- Iniciales del paciente --%>
                    <div><%-- Bloque de datos --%>
                        <strong><%= SigouamStore.escHtml(tope.getResumen()) %></strong><br><%-- Resumen de la consulta --%>
                        <small><%= SigouamStore.escHtml(tope.getDiagnosticoResumen()) %></small><%-- Diagnóstico --%>
                    </div><%-- Fin del bloque de datos --%>
                </div><%-- Fin del banner --%>
                <div class="dato-box"><%-- Caja de detalles --%>
                    <strong>Síntomas:</strong> <%= SigouamStore.escHtml(tope.getSintomas() != null ? tope.getSintomas() : "—") %><br><%-- Síntomas (o guion si no hay) --%>
                    <strong>Signos:</strong> <%= SigouamStore.escHtml(tope.getSignosVitales() != null ? tope.getSignosVitales() : "—") %><br><%-- Signos vitales (o guion si no hay) --%>
                    <strong>Acciones:</strong> <%= tope.getAcciones() != null ? tope.getAcciones().tamanio() : 0 %><%-- Número de indicaciones --%>
                </div><%-- Fin de la caja --%>
            <% } %><%-- Fin del if --%>

            <div id="mensajeHistorial" style="display:none; margin-top:12px; margin-bottom:0;"></div><%-- Espacio para mensajes del JavaScript --%>

            <form method="post" action="historial" id="formRetirarHistorial" style="margin-top:15px;"><%-- Formulario para retirar la consulta del tope --%>
                <input type="hidden" name="accion" value="pop"><%-- Acción pop de la pila --%>
                <button type="submit" class="btn-outline" <%= historial.isEmpty() ? "disabled" : "" %>><%-- Botón (deshabilitado si está vacío) --%>
                    Retirar consulta<%-- Texto del botón --%>
                </button><%-- Fin del botón --%>
            </form><%-- Fin del formulario --%>
        </section><%-- Fin de la columna izquierda --%>

        <%-- Columna derecha: pila completa --%>
        <section class="tarjeta col-der"><%-- Columna derecha --%>
            <h3>Pacientes atendidos</h3><%-- Título de la tarjeta --%>

            <div class="lista-pacientes" style="margin-top:12px;"><%-- Lista de consultas --%>
                <% if (consultas.length == 0) { %><%-- Si no hay consultas --%>
                    <div class="dato-box">Sin consultas registradas hoy.</div><%-- Aviso de lista vacía --%>
                <% } %><%-- Fin del if --%>
                <% // Bloque Java
                    for (int i = 0; i < consultas.length; i++) { // Recorre las consultas
                        Consulta c = consultas[i]; // Consulta actual
                        Paciente p = c.getPaciente(); // Paciente de la consulta
                %><%-- Fin del bloque Java --%>
                    <div class="paciente <%= i == 0 ? "seleccionado" : "" %>"><%-- Fila de la consulta (resalta el tope) --%>
                        <div class="avatar <%= i == 0 ? "azul" : "" %>"><%= i == 0 ? "TOP" : String.format("%02d", i + 1) %></div><%-- Círculo con TOP o el número de posición --%>
                        <div class="info"><%-- Bloque de datos --%>
                            <strong>#<%= c.getId() %> <%= SigouamStore.escHtml(p != null ? p.getNombre_o_curp() : "—") %></strong><%-- Número de consulta y nombre del paciente --%>
                            <p><%-- Párrafo de detalles --%>
                                <%= SigouamStore.escHtml(c.getDiagnosticoResumen()) %><%-- Diagnóstico --%>
                                · Fin <%= c.getHoraFinTexto() %><%-- Hora de fin --%>
                                · <%= c.getAcciones() != null ? c.getAcciones().tamanio() : 0 %> acciones<%-- Número de indicaciones --%>
                            </p><%-- Fin del párrafo --%>
                        </div><%-- Fin del bloque de datos --%>
                        <% if (p != null) { %><%-- Si hay paciente --%>
                            <span class="tag <%= p.getPrioridadClase() %>"><%= p.getPrioridadTexto() %></span><%-- Etiqueta de prioridad --%>
                        <% } %><%-- Fin del if --%>
                    </div><%-- Fin de la fila --%>
                <% } %><%-- Fin del for --%>
            </div><%-- Fin de la lista --%>
        </section><%-- Fin de la columna derecha --%>
    </div><%-- Fin de las columnas --%>
</main><%-- Fin del contenedor principal --%>
