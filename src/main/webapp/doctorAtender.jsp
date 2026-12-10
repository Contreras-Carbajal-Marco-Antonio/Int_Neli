<%@ page contentType="text/html;charset=UTF-8" language="java" %><%-- Página HTML en UTF-8 escrita con Java --%>
<%@ page import="mx.edu.utez.int_nelida.SigouamStore" %><%-- Importa el almacén de datos en memoria --%>
<%@ page import="mx.edu.utez.int_nelida.Adicionales.*" %><%-- Importa modelos y estructuras propias --%>
<%-- Preparación de datos para la vista Atender del doctor --%>
<% // Bloque Java que prepara los datos
    SigouamStore.inicializar(application); // Asegura que las estructuras existan
    ColaPrioridad cola = SigouamStore.colaTriage(application); // Cola de prioridad de triage
    Paciente[] espera = cola.aArreglo(); // Pacientes en orden de atención
    Paciente enAtencion = SigouamStore.pacienteEnAtencion(application); // Paciente en revisión actual (o null)
    boolean hayEnRevision = enAtencion != null; // true si ya hay un paciente en consulta
    int total = cola.tamanio(); // Total de pacientes en espera
    int altas = cola.contarPorPrioridad(1); // Pacientes con prioridad alta
    long promedio = cola.esperaPromedioMinutos(); // Minutos de espera promedio

    String errorAtender = (String) session.getAttribute("errorAtender"); // Error de la última acción (sin AJAX)
    session.removeAttribute("errorAtender"); // Lo borra para que no se repita
    String exitoAtender = (String) session.getAttribute("exitoAtender"); // Mensaje de éxito (sin AJAX)
    session.removeAttribute("exitoAtender"); // Lo borra para que no se repita
    String msgTexto = errorAtender != null ? errorAtender : exitoAtender; // Mensaje a mostrar
    String msgClase = errorAtender != null ? "mensaje-error" : (exitoAtender != null ? "mensaje-exito" : ""); // Clase CSS del mensaje
%><%-- Fin del bloque Java --%>

<main class="contenedor"><%-- Contenedor principal de la vista --%>
    <%-- Encabezado de la sección --%>
    <div class="titulo-seccion"><%-- Encabezado de la sección --%>
        <div><%-- Bloque de títulos --%>
            <small class="verde">● Servicio operativo <span style="color:#64748b; font-weight:normal;">· Lista de espera y llamado a consulta</span></small><%-- Estado del servicio --%>
            <h2>Atención de Pacientes</h2><%-- Título de la vista --%>
        </div><%-- Fin del bloque de títulos --%>
        <span class="pill-info"><%= total %> en espera · <%= hayEnRevision ? "Paciente en revisión" : "Consultorio disponible" %></span><%-- Resumen de estado --%>
    </div><%-- Fin del encabezado --%>

    <div class="columnas"><%-- Contenedor de dos columnas --%>
        <%-- Columna izquierda: estado del paciente en revisión --%>
        <section class="tarjeta col-izq"><%-- Columna izquierda --%>
            <div class="fila-space"><%-- Fila del título --%>
                <div><%-- Bloque de títulos --%>
                    <h3>Paciente en revisión</h3><%-- Título de la tarjeta --%>
                    <small><%= hayEnRevision ? "Consulta activa · ID #" + enAtencion.getId() : "Sin paciente en consulta" %></small><%-- Estado de la consulta --%>
                </div><%-- Fin del bloque de títulos --%>
                <% if (hayEnRevision) { %><%-- Si hay paciente en revisión --%>
                    <span class="pill-info"><%= SigouamStore.escHtml(enAtencion.getConsultorio() != null ? enAtencion.getConsultorio() : "Consultorio") %></span><%-- Consultorio asignado --%>
                <% } %><%-- Fin del if --%>
            </div><%-- Fin de la fila --%>

            <% if (!hayEnRevision) { %><%-- Si no hay paciente en revisión --%>
                <div class="dato-box" style="margin-top:12px;"><%-- Caja informativa --%>
                    No hay ningún paciente en revisión en este momento. Llama al siguiente paciente de la lista de espera para iniciar consulta.<%-- Aviso --%>
                </div><%-- Fin de la caja --%>
                <div class="fila-botones" style="margin-top:12px;"><%-- Fila de botones --%>
                    <a href="index.jsp?vista=historial" class="btn-outline" style="text-decoration:none;padding:10px 14px;text-align:center;flex:1;">Ver Historial</a><%-- Enlace al historial --%>
                </div><%-- Fin de la fila --%>
            <% } else { %><%-- Si hay un paciente en revisión --%>
                <div class="banner-paciente" style="margin-top:12px; justify-content:flex-start; gap:12px;"><%-- Tarjeta del paciente en revisión --%>
                    <div class="avatar azul grande"><%= SigouamStore.escHtml(enAtencion.getIniciales()) %></div><%-- Iniciales del paciente --%>
                    <div style="flex:1;"><%-- Datos del paciente --%>
                        <strong><%= SigouamStore.escHtml(enAtencion.getNombre_o_curp()) %></strong><br><%-- Nombre del paciente --%>
                        <small><%= enAtencion.getEdad() %> años · <%= SigouamStore.escHtml(enAtencion.getGenero()) %></small><br><%-- Edad y género --%>
                        <small>Motivo: <%= SigouamStore.escHtml(enAtencion.getMotivo()) %></small><%-- Motivo --%>
                    </div><%-- Fin de los datos --%>
                    <span class="tag <%= enAtencion.getPrioridadClase() %>"><%= enAtencion.getPrioridadTexto() %></span><%-- Etiqueta de prioridad --%>
                </div><%-- Fin del banner --%>

                <div class="alerta-amarilla"><%-- Aviso de bloqueo mientras está en revisión --%>
                    Ya hay un paciente en revisión. Debes terminar la consulta actual en Consultorio Médico antes de llamar a otro paciente.<%-- Explicación del bloqueo --%>
                </div><%-- Fin del aviso --%>

                <div class="fila-botones" style="margin-top:12px;"><%-- Fila de botones --%>
                    <a href="index.jsp?vista=consultorio" class="btn-azul" style="text-decoration:none;padding:10px 14px;text-align:center;flex:1;">Ir a Consultorio Médico →</a><%-- Enlace para atenderlo --%>
                </div><%-- Fin de la fila --%>
            <% } %><%-- Fin del if --%>
        </section><%-- Fin de la columna izquierda --%>

        <%-- Columna derecha: lista de espera (solo lectura + llamar siguiente) --%>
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
                <span style="width: 38%;">PRIORIDAD Y PACIENTE</span><%-- Columna de paciente --%>
                <span style="width: 34%;">MOTIVO</span><%-- Columna de motivo --%>
                <span style="width: 14%; text-align: center;">LLEGADA</span><%-- Columna de hora de llegada --%>
                <span style="width: 14%; text-align: right;">ESPERA</span><%-- Columna de tiempo de espera --%>
            </div><%-- Fin del encabezado --%>

            <div class="lista-pacientes"><%-- Lista de pacientes --%>
                <% if (total == 0) { %><%-- Si no hay pacientes --%>
                    <div class="dato-box" style="margin-top:12px;">No hay pacientes en la lista de espera.</div><%-- Aviso de cola vacía --%>
                <% } %><%-- Fin del if --%>
                <% // Bloque Java
                    for (int i = 0; i < espera.length; i++) { // Recorre los pacientes
                        Paciente p = espera[i]; // Paciente actual
                        boolean primero = i == 0; // true si es el siguiente en ser atendido
                %><%-- Fin del bloque Java --%>
                    <div class="paciente <%= primero ? "seleccionado" : "" %> fila-tabla"><%-- Fila del paciente (resalta el primero) --%>
                        <div style="width: 38%; display: flex; align-items: center; gap: 10px;"><%-- Columna de paciente --%>
                            <div class="avatar <%= primero ? "azul" : "" %>"><%= SigouamStore.escHtml(p.getIniciales()) %></div><%-- Iniciales del paciente --%>
                            <div><%-- Bloque de datos --%>
                                <strong>#<%= p.getId() %> <%= SigouamStore.escHtml(p.getNombre_o_curp()) %></strong><%-- Id y nombre --%>
                                <% if (primero) { %><%-- Si es el siguiente en la fila --%>
                                    <span style="color:#0b5394; font-size:11px; font-weight:bold;"> ● SIGUIENTE</span><%-- Etiqueta de siguiente --%>
                                <% } %><br><%-- Salto de línea --%>
                                <span class="tag <%= p.getPrioridadClase() %>">● <%= p.getPrioridadTexto() %></span><%-- Etiqueta de prioridad --%>
                            </div><%-- Fin del bloque de datos --%>
                        </div><%-- Fin de la columna --%>
                        <span style="width: 34%; font-size: 13px;"><%= SigouamStore.escHtml(p.getMotivo()) %></span><%-- Motivo de consulta --%>
                        <span style="width: 14%; text-align: center; color: #64748b;"><%= p.getHoraLlegadaTexto() %></span><%-- Hora de llegada --%>
                        <strong style="width: 14%; text-align: right; <%= p.getPrioridad() == 1 ? "color:#dc2626;" : "" %>"><%= p.getMinutosEspera() %> min</strong><%-- Tiempo de espera (rojo si es prioridad alta) --%>
                    </div><%-- Fin de la fila --%>
                <% } %><%-- Fin del for --%>
            </div><%-- Fin de la lista --%>

            <form method="post" action="atender" id="formLlamarAtender" class="fila-space" style="margin-top: 20px; align-items: flex-end;"><%-- Formulario para llamar al siguiente paciente --%>
                <input type="hidden" name="accion" value="llamar"><%-- Acción llamar --%>
                <div style="width: 35%;"><%-- Columna del consultorio --%>
                    <label for="selectConsultorioAtender">Consultorio asignado</label><%-- Etiqueta del consultorio --%>
                    <select name="consultorio" id="selectConsultorioAtender" <%= (total == 0 || hayEnRevision) ? "disabled" : "" %>><%-- Lista de consultorios (deshabilitada si no se puede llamar) --%>
                        <option>Consultorio 01</option><%-- Consultorio 01 --%>
                        <option selected>Consultorio 02</option><%-- Consultorio 02 (por defecto) --%>
                        <option>Consultorio 03</option><%-- Consultorio 03 --%>
                    </select><%-- Fin de la lista --%>
                </div><%-- Fin de la columna --%>
                <button type="submit" id="btnLlamarAtender" class="btn-azul" style="padding: 10px 20px;" <%= (total == 0 || hayEnRevision) ? "disabled" : "" %>><%-- Botón (deshabilitado si no hay pacientes o si ya hay uno en revisión) --%>
                    Llamar siguiente paciente<%-- Texto del botón --%>
                </button><%-- Fin del botón --%>
            </form><%-- Fin del formulario --%>

            <% if (hayEnRevision) { %><%-- Si hay un paciente en revisión --%>
                <div class="alerta-amarilla" style="margin-top:12px;"><%-- Aviso claro debajo del botón --%>
                    No se puede llamar a otro paciente mientras haya un paciente en revisión. Termina su consulta primero en Consultorio Médico.<%-- Explicación --%>
                </div><%-- Fin del aviso --%>
            <% } %><%-- Fin del if --%>

            <div id="mensajeAtender" class="<%= msgClase %>" style="display:<%= msgTexto != null ? "block" : "none" %>; margin-top:12px; margin-bottom:0;"><%-- Mensaje de éxito o error al llamar --%>
                <%= msgTexto != null ? SigouamStore.escHtml(msgTexto) : "" %><%-- Texto del mensaje escapado --%>
            </div><%-- Fin del mensaje --%>
        </section><%-- Fin de la columna derecha --%>
    </div><%-- Fin de las columnas --%>
</main><%-- Fin del contenedor principal --%>
