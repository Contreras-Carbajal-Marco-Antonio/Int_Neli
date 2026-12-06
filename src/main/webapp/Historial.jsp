<%@ page contentType="text/html;charset=UTF-8" language="java" %><%-- Página HTML en UTF-8 escrita con Java --%>
<%@ page import="mx.edu.utez.int_nelida.SigouamStore" %><%-- Importa el almacén de datos en memoria --%>
<%@ page import="mx.edu.utez.int_nelida.Adicionales.*" %><%-- Importa modelos y estructuras propias --%>
<% // Bloque Java que prepara los datos de la página
    SigouamStore.inicializar(application); // Asegura que las estructuras existan
    Pila<Consulta> historial = SigouamStore.historial(application); // Obtiene la pila de consultas
    Consulta[] consultas = historial.aArreglo(new Consulta[0]); // Copia la pila a arreglo (tope primero)
    Consulta tope = historial.isEmpty() ? null : historial.peek(); // Consulta más reciente o null
%><%-- Fin del bloque Java --%>

<main class="contenedor"><%-- Contenedor principal de la vista --%>
    <div class="titulo-seccion"><%-- Encabezado de la sección --%>
        <div><%-- Bloque de títulos --%>
            <small class="verde">● Servicio operativo</small><%-- Estado del servicio --%>
            <h2>Historial de consultas del día</h2><%-- Título de la vista --%>
        </div><%-- Fin del bloque de títulos --%>
        <span class="pill-info"><%= historial.tamanio() %> consultas</span><%-- Total de consultas en la pila --%>
    </div><%-- Fin del encabezado --%>

    <div class="columnas"><%-- Contenedor de dos columnas --%>
        <section class="tarjeta col-izq"><%-- Columna izquierda: tope de la pila --%>
            <div class="fila-space"><%-- Fila del título --%>
                <div><%-- Bloque de títulos --%>
                    <h3>Tope del historial</h3><%-- Título de la tarjeta --%>
                    <small>Consulta más reciente</small><%-- Descripción --%>
                </div><%-- Fin del bloque de títulos --%>
            </div><%-- Fin de la fila del título --%>

            <% if (tope == null) { %><%-- Si la pila está vacía --%>
                <div class="dato-box" style="margin-top:12px;">El historial está vacío. Finaliza una consulta en Consultorio.</div><%-- Mensaje de vacío --%>
            <% } else { // Si hay al menos una consulta
                Paciente p = tope.getPaciente(); // Paciente de la consulta del tope
            %><%-- Fin del bloque Java --%>
                <div class="banner-paciente" style="margin-top:12px; justify-content:flex-start; gap:12px;"><%-- Banner del paciente (avatar y texto juntos a la izquierda) --%>
                    <div class="avatar azul grande"><%= p != null ? p.getIniciales() : "??" %></div><%-- Iniciales del paciente --%>
                    <div><%-- Bloque de texto --%>
                        <strong><%= tope.getResumen() %></strong><br><%-- Resumen de la consulta --%>
                        <small><%= tope.getImpresionDiagnostica() != null ? tope.getImpresionDiagnostica() : "Sin impresión diagnóstica" %></small><%-- Diagnóstico o texto por defecto --%>
                    </div><%-- Fin del bloque de texto --%>
                </div><%-- Fin del banner --%>
                <div class="dato-box"><%-- Caja con detalles --%>
                    <strong>Síntomas:</strong> <%= tope.getSintomas() != null ? tope.getSintomas() : "—" %><br><%-- Síntomas o guion --%>
                    <strong>Signos:</strong> <%= tope.getSignosVitales() != null ? tope.getSignosVitales() : "—" %><br><%-- Signos vitales o guion --%>
                    <strong>Acciones:</strong> <%= tope.getAcciones() != null ? tope.getAcciones().tamanio() : 0 %><%-- Número de acciones clínicas --%>
                </div><%-- Fin de la caja de detalles --%>
            <% } %><%-- Fin del if/else --%>

            <form method="post" action="historial" style="margin-top:15px;"><%-- Formulario que envía a HistorialServlet --%>
                <input type="hidden" name="accion" value="pop"><%-- Acción: sacar el tope --%>
                <button type="submit" class="btn-outline" <%= historial.isEmpty() ? "disabled" : "" %><%-- Se desactiva si la pila está vacía --%>
                        onclick="return confirm('¿Retirar la consulta del tope para reevaluarla?');"><%-- Pide confirmación antes de enviar --%>
                    Retirar consulta<%-- Texto del botón --%>
                </button><%-- Fin del botón --%>
            </form><%-- Fin del formulario --%>
        </section><%-- Fin de la columna izquierda --%>

        <section class="tarjeta col-der"><%-- Columna derecha: pila completa --%>
            <h3>Pila completa</h3><%-- Título de la tarjeta --%>

            <div class="lista-pacientes" style="margin-top:12px;"><%-- Lista de consultas --%>
                <% if (consultas.length == 0) { %><%-- Si no hay consultas --%>
                    <div class="dato-box">Sin consultas registradas hoy.</div><%-- Mensaje de vacío --%>
                <% } %><%-- Fin del if --%>
                <% for (int i = 0; i < consultas.length; i++) { // Recorre cada consulta de la pila
                    Consulta c = consultas[i]; // Consulta actual
                    Paciente p = c.getPaciente(); // Paciente de la consulta
                %><%-- Fin del bloque Java --%>
                <div class="paciente <%= i == 0 ? "seleccionado" : "" %>"><%-- Fila; la primera (tope) se resalta --%>
                    <div class="avatar <%= i == 0 ? "azul" : "" %>"><%= i == 0 ? "TOP" : String.format("%02d", i + 1) %></div><%-- "TOP" o número de posición --%>
                    <div class="info"><%-- Bloque de información --%>
                        <strong>#<%= c.getId() %> <%= p != null ? p.getNombre_o_curp() : "—" %></strong><%-- Id y nombre del paciente --%>
                        <p><%-- Línea de detalles --%>
                            <%= c.getImpresionDiagnostica() != null && !c.getImpresionDiagnostica().isEmpty() /* Si hay diagnóstico */
                                    ? c.getImpresionDiagnostica() : "Sin diagnóstico" %><%-- Muestra diagnóstico o texto por defecto --%>
                            · Fin <%= c.getHoraFinTexto() %><%-- Hora de fin --%>
                            · <%= c.getAcciones() != null ? c.getAcciones().tamanio() : 0 %> acciones<%-- Número de acciones --%>
                        </p><%-- Fin de detalles --%>
                    </div><%-- Fin del bloque de información --%>
                    <% if (p != null) { %><%-- Si hay paciente --%>
                        <span class="tag <%= p.getPrioridadClase() %>"><%= p.getPrioridadTexto() %></span><%-- Etiqueta de prioridad con color --%>
                    <% } %><%-- Fin del if --%>
                </div><%-- Fin de la fila --%>
                <% } %><%-- Fin del for --%>
            </div><%-- Fin de la lista --%>
        </section><%-- Fin de la columna derecha --%>
    </div><%-- Fin de las columnas --%>
</main><%-- Fin del contenedor principal --%>
