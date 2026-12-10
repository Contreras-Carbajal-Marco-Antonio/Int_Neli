<%@ page contentType="text/html;charset=UTF-8" language="java" %><%-- Página HTML en UTF-8 escrita con Java --%>
<%@ page import="mx.edu.utez.int_nelida.SigouamStore" %><%-- Importa el almacén de datos en memoria --%>
<%@ page import="mx.edu.utez.int_nelida.Adicionales.*" %><%-- Importa modelos y estructuras propias --%>
<%-- Preparación de datos del consultorio --%>
<% // Bloque Java que prepara los datos
    SigouamStore.inicializar(application); // Asegura que las estructuras existan
    ColaPrioridad cola = SigouamStore.colaTriage(application); // Cola de prioridad de triage
    Paciente[] espera = cola.aArreglo(); // Pacientes en espera
    Paciente enAtencion = SigouamStore.pacienteEnAtencion(application); // Paciente en consulta (o null)
    Consulta borrador = SigouamStore.consultaBorrador(application); // Consulta en borrador (o null)
    Pila<AccionClinica> pilaAcciones = SigouamStore.deshacer(application); // Pila de indicaciones de la consulta
    AccionClinica[] acciones = pilaAcciones.aArregloCronologico(new AccionClinica[0]); // Indicaciones en orden de captura
    Medicamento[] medsDisponibles = SigouamStore.medicamentosDisponibles(application); // Medicamentos con existencias
    String errorConsultorio = (String) session.getAttribute("errorConsultorio"); // Error de la última acción
    session.removeAttribute("errorConsultorio"); // Lo borra para que no se repita
%><%-- Fin del bloque Java --%>

<main class="contenedor"><%-- Contenedor principal de la vista --%>
    <%-- Encabezado de la sección --%>
    <div class="titulo-seccion"><%-- Encabezado de la sección --%>
        <div><%-- Bloque de títulos --%>
            <small class="verde">● Servicio operativo</small><%-- Estado del servicio --%>
            <h2>Panel de atención de urgencias</h2><%-- Título de la vista --%>
        </div><%-- Fin del bloque de títulos --%>
        <span class="pill-info"><%= cola.tamanio() %> pacientes en espera · <%= enAtencion != null ? "En consulta" : "Sin paciente" %></span><%-- Pacientes en espera y estado de la consulta --%>
    </div><%-- Fin del encabezado --%>

    <div class="columnas"><%-- Contenedor de dos columnas --%>
        <%-- Columna izquierda: pacientes en espera --%>
        <section class="tarjeta col-izq"><%-- Columna izquierda --%>
            <div class="fila-space"><%-- Fila del título --%>
                <h3>Pacientes en espera</h3><%-- Título de la tarjeta --%>
                <span class="circulo-azul"><%= cola.tamanio() %></span><%-- Total en círculo azul --%>
            </div><%-- Fin de la fila --%>
            <small>Ordenados por prioridad clínica</small><%-- Descripción --%>

            <div class="lista-pacientes"><%-- Lista de pacientes --%>
                <% if (espera.length == 0) { %><%-- Si no hay pacientes --%>
                    <div class="dato-box">Cola vacía. Registra pacientes en Triage.</div><%-- Aviso de cola vacía --%>
                <% } %><%-- Fin del if --%>
                <% // Bloque Java
                    for (int i = 0; i < espera.length; i++) { // Recorre los pacientes
                        Paciente p = espera[i]; // Paciente actual
                %><%-- Fin del bloque Java --%>
                    <div class="paciente <%= i == 0 ? "seleccionado" : "" %>"><%-- Fila del paciente (resalta el primero) --%>
                        <div class="avatar <%= i == 0 ? "azul" : "" %>"><%= SigouamStore.escHtml(p.getIniciales()) %></div><%-- Iniciales del paciente --%>
                        <div class="info"><%-- Bloque de datos --%>
                            <strong>#<%= p.getId() %> <%= SigouamStore.escHtml(p.getNombre_o_curp()) %></strong><%-- Id y nombre --%>
                            <p><%= SigouamStore.escHtml(p.getMotivo()) %></p><%-- Motivo de consulta --%>
                        </div><%-- Fin del bloque de datos --%>
                        <span class="tag <%= p.getPrioridadClase() %>"><%= p.getPrioridadTexto() %></span><%-- Etiqueta de prioridad --%>
                    </div><%-- Fin de la fila --%>
                <% } %><%-- Fin del for --%>
            </div><%-- Fin de la lista --%>

            <hr><%-- Línea separadora --%>
            <small>Para llamar al siguiente paciente usa Atender → “Llamar siguiente paciente”.</small><%-- Indicación para llamar pacientes --%>
            <div class="fila-botones" style="margin-top:10px;"><%-- Fila de botones --%>
                <a href="index.jsp?vista=atender" class="btn-azul" style="text-decoration:none;padding:10px 14px;">Ir a Atender</a><%-- Enlace a atender --%>
            </div><%-- Fin de la fila --%>
        </section><%-- Fin de la columna izquierda --%>

        <%-- Columna derecha: paciente en atención --%>
        <section class="tarjeta col-der" id="cardPacienteAtencion"><%-- Columna derecha --%>
            <% if (enAtencion == null) { %><%-- Si no hay paciente en consulta --%>
                <h3>Paciente en atención</h3><%-- Título de la tarjeta --%>
                <div id="mensajeConsultorio" style="display:none; margin-top:12px; margin-bottom:0;"></div><%-- Espacio para mensajes del JavaScript --%>
                <div class="dato-box" style="margin-top:12px;"><%-- Caja de aviso --%>
                    No hay paciente en consulta. Llama al siguiente desde Atender.<%-- Aviso de que no hay paciente --%>
                </div><%-- Fin de la caja --%>
                <div class="fila-botones" style="margin-top:12px;"><%-- Fila de botones --%>
                    <a href="index.jsp?vista=atender" class="btn-azul" style="text-decoration:none;padding:10px 14px;text-align:center;">Ir a Atender</a><%-- Enlace a atender --%>
                    <a href="index.jsp?vista=historial" class="btn-outline" style="text-decoration:none;padding:10px 14px;text-align:center;">Ver Historial</a><%-- Enlace al historial --%>
                </div><%-- Fin de la fila --%>
            <% } else { %><%-- Si hay paciente en consulta --%>
                <div class="fila-space"><%-- Fila del título --%>
                    <div><%-- Bloque de títulos --%>
                        <h3>Paciente en atención</h3><%-- Título de la tarjeta --%>
                        <small>Consulta activa · ID #<%= enAtencion.getId() %></small><%-- Id del paciente --%>
                    </div><%-- Fin del bloque de títulos --%>
                    <span class="pill-info"><%= SigouamStore.escHtml(enAtencion.getConsultorio() != null ? enAtencion.getConsultorio() : "Consultorio") %></span><%-- Consultorio asignado --%>
                </div><%-- Fin de la fila --%>

                <%-- Banner con datos del paciente --%>
                <div class="banner-paciente"><%-- Banner del paciente --%>
                    <div class="avatar azul grande"><%= SigouamStore.escHtml(enAtencion.getIniciales()) %></div><%-- Iniciales del paciente --%>
                    <div><%-- Bloque de datos --%>
                        <strong><%= SigouamStore.escHtml(enAtencion.getNombre_o_curp()) %></strong><br><%-- Nombre del paciente --%>
                        <small><%= SigouamStore.escHtml(enAtencion.getGenero()) %> · Motivo: <%= SigouamStore.escHtml(enAtencion.getMotivo()) %></small><%-- Género y motivo --%>
                    </div><%-- Fin del bloque de datos --%>
                    <div><small>EDAD</small><br><strong><%= enAtencion.getEdad() %> años</strong></div><%-- Edad --%>
                    <%--<div><small>ALERGIAS</small><br><strong><%= SigouamStore.escHtml(enAtencion.getAlergias()) %></strong></div>--%>
                    <div><small>TRIAGE</small><br><strong>Prioridad <%= enAtencion.getPrioridadTexto().toLowerCase() %></strong></div><%-- Prioridad en texto --%>
                    <span class="tag <%= enAtencion.getPrioridadClase() %>"><%= enAtencion.getPrioridadTexto() %></span><%-- Etiqueta de prioridad --%>
                </div><%-- Fin del banner --%>

                <%-- Formulario principal de consulta --%>
                <form method="post" action="consultorio" id="formConsultorio" novalidate><%-- Formulario de la consulta (lo valida el JavaScript) --%>
                    <div class="sub-columnas"><%-- Contenedor de dos cajas --%>
                        <%-- Card de evaluación clínica --%>
                        <div class="caja-interna"><%-- Caja de evaluación clínica --%>
                            <div class="fila-space"><%-- Fila del título --%>
                                <h4>Evaluación clínica</h4><%-- Título de la caja --%>
                                <span class="tag baja">BORRADOR</span><%-- Etiqueta de borrador --%>
                            </div><%-- Fin de la fila --%>

                            <label for="inputSintomas">Sintomatología</label><%-- Etiqueta de síntomas --%>
                            <textarea name="sintomas" id="inputSintomas" rows="2" placeholder="Síntomas"><%= SigouamStore.escHtml(borrador != null && borrador.getSintomas() != null ? borrador.getSintomas() : "") %></textarea><%-- Campo de síntomas (con lo guardado) --%>

                            <label for="inputSignos">Signos vitales</label><%-- Etiqueta de signos vitales --%>
                            <input type="text" name="signos" id="inputSignos" placeholder="PA / FC / Temp"<%-- Campo de signos vitales --%>
                                   value="<%= SigouamStore.escHtml(borrador != null && borrador.getSignosVitales() != null ? borrador.getSignosVitales() : "") %>"><%-- Signos guardados en el borrador --%>

                            <div class="fila-space gap"><%-- Fila de antecedentes y observaciones --%>
                                <div style="flex:1;"><%-- Columna de antecedentes --%>
                                    <label for="inputAntecedentes">Antecedentes</label><%-- Etiqueta de antecedentes --%>
                                    <textarea name="antecedentes" id="inputAntecedentes" rows="2"><%= SigouamStore.escHtml(borrador != null && borrador.getAntecedentes() != null ? borrador.getAntecedentes() : "") %></textarea><%-- Campo de antecedentes (con lo guardado) --%>
                                </div><%-- Fin de la columna --%>
                                <div style="flex:1;"><%-- Columna de observaciones --%>
                                    <label for="inputObservaciones">Observaciones <span style="color:#64748b;font-weight:normal;">(Opcional)</span></label><%-- Etiqueta de observaciones (opcional) --%>
                                    <textarea name="observaciones" id="inputObservaciones" rows="2"><%= SigouamStore.escHtml(borrador != null && borrador.getObservaciones() != null ? borrador.getObservaciones() : "") %></textarea><%-- Campo de observaciones (con lo guardado) --%>
                                </div><%-- Fin de la columna --%>
                            </div><%-- Fin de la fila --%>
                        </div><%-- Fin de la caja --%>

                        <%-- Card de diagnóstico y receta --%>
                        <div class="caja-interna"><%-- Caja de diagnóstico y receta --%>
                            <h4>Diagnóstico y receta</h4><%-- Título de la caja --%>

                            <div id="listaAccionesConsultorio" style="margin-top: 15px"><%-- Lista de indicaciones agregadas --%>
                                <% if (acciones.length == 0) { %><%-- Si no hay indicaciones --%>
                                    <div class="dato-box">Sin acciones.</div><%-- Aviso de lista vacía --%>
                                <% } %><%-- Fin del if --%>
                                <% // Bloque Java
                                    for (int i = 0; i < acciones.length; i++) { // Recorre las indicaciones
                                        AccionClinica a = acciones[i]; // Indicación actual
                                %><%-- Fin del bloque Java --%>
                                    <div class="item-receta"><%-- Fila de la indicación --%>
                                        <span class="num"><%= i + 1 %></span><%-- Número de la indicación --%>
                                        <div><%-- Bloque de datos --%>
                                            <strong><%= SigouamStore.escHtml(a.getDescripcion()) %></strong><br><%-- Descripción --%>
                                            <small><%= SigouamStore.escHtml(a.getTipo()) %><%-- Tipo de indicación --%>
                                                <% if (a.esMedicamento()) { %><%-- Si es medicamento --%>
                                                    · <%= SigouamStore.escHtml(a.getDosis()) %> · <%= SigouamStore.escHtml(a.getFrecuencia()) %> · x<%= a.getCantidad() %><%-- Dosis, frecuencia y cantidad --%>
                                                <% } %><%-- Fin del if --%>
                                                · <%= a.getHoraTexto() %><%-- Hora en que se agregó --%>
                                            </small><%-- Fin del texto pequeño --%>
                                        </div><%-- Fin del bloque de datos --%>
                                    </div><%-- Fin de la fila --%>
                                <% } %><%-- Fin del for --%>
                            </div><%-- Fin de la lista --%>

                            <hr><%-- Línea separadora --%>
                            <label for="selectTipoIndicacion">Nueva indicación</label><%-- Etiqueta del tipo de indicación --%>
                            <select name="tipo" id="selectTipoIndicacion"><%-- Lista de tipos --%>
                                <option value="medicamento">Medicamento</option><%-- Medicamento --%>
                                <option value="diagnostico">Diagnóstico</option><%-- Diagnóstico --%>
                                <option value="estudio">Estudio</option><%-- Estudio --%>
                            </select><%-- Fin de la lista --%>

                            <%-- Campos para medicamento --%>
                            <div id="camposMedicamento"><%-- Campos de medicamento --%>
                                <select name="medicamentoId" id="selectMedicamento" style="margin-top:8px;"><%-- Lista de medicamentos --%>
                                    <% if (medsDisponibles.length == 0) { %><%-- Si no hay medicamentos con existencias --%>
                                        <option value="">Sin medicamentos con existencias disponibles</option><%-- Opción de aviso --%>
                                    <% } else { %><%-- Si hay medicamentos --%>
                                        <option value="">Seleccionar medicamento...</option><%-- Opción vacía --%>
                                        <% // Bloque Java
                                            for (int i = 0; i < medsDisponibles.length; i++) { // Recorre los medicamentos disponibles
                                                Medicamento m = medsDisponibles[i]; // Medicamento actual
                                        %><%-- Fin del bloque Java --%>
                                            <option value="<%= m.getId() %>" data-existencia="<%= m.getCantidad() %>" data-nombre="<%= SigouamStore.escHtml(m.getNombre()) %>"><%= SigouamStore.escHtml(m.getNombre()) %></option><%-- Opción con id, existencias y nombre --%>
                                        <% } %><%-- Fin del for --%>
                                    <% } %><%-- Fin del if --%>
                                </select><%-- Fin de la lista --%>
                                <div class="fila-space gap" style="margin-top: 8px;"><%-- Fila de dosis, frecuencia y cantidad --%>
                                    <input type="text" name="dosis" id="inputDosis" placeholder="Dosis"><%-- Campo de dosis --%>
                                    <input type="text" name="frecuencia" id="inputFrecuencia" placeholder="Frecuencia"><%-- Campo de frecuencia --%>
                                    <input type="number" name="cantidad" id="inputCantidad" min="1" step="1" value="1" placeholder="Cant."><%-- Campo de cantidad (mínimo 1) --%>
                                </div><%-- Fin de la fila --%>
                            </div><%-- Fin de los campos de medicamento --%>

                            <%-- Campo para diagnóstico --%>
                            <div id="camposDiagnostico" style="display:none; margin-top:8px;"><%-- Campos de diagnóstico (ocultos al inicio) --%>
                                <textarea name="diagnosticoTexto" id="inputDiagnostico" rows="2" placeholder="Escribe el diagnóstico"></textarea><%-- Campo del diagnóstico --%>
                            </div><%-- Fin de los campos --%>

                            <%-- Campo para estudio --%>
                            <div id="camposEstudio" style="display:none; margin-top:8px;"><%-- Campos de estudio (ocultos al inicio) --%>
                                <textarea name="estudioTexto" id="inputEstudio" rows="2" placeholder="Escribe el estudio solicitado"></textarea><%-- Campo del estudio --%>
                            </div><%-- Fin de los campos --%>

                            <button type="submit" name="accion" value="agregar_accion" id="btnAgregarAccion" class="btn-outline full" style="margin-top:10px;"><%-- Botón para agregar la indicación --%>
                                + Añadir<%-- Texto del botón --%>
                            </button><%-- Fin del botón --%>

                            <div id="errorAgregarAccion" class="mensaje-error" style="display:none; margin-top:8px; margin-bottom:0;"></div><%-- Mensaje de error al agregar --%>
                        </div><%-- Fin de la caja --%>
                    </div><%-- Fin del contenedor de cajas --%>

                    <div id="mensajeConsultorio" class="<%= errorConsultorio != null ? "mensaje-error" : "" %>" style="display:<%= errorConsultorio != null ? "block" : "none" %>; margin-top:12px; margin-bottom:0;"><%-- Mensaje de error (visible solo si hay error) --%>
                        <%= errorConsultorio != null ? SigouamStore.escHtml(errorConsultorio) : "" %><%-- Texto del error escapado --%>
                    </div><%-- Fin del mensaje --%>

                    <div class="fila-space" style="margin-top: 15px;"><%-- Fila de botones finales --%>
                        <div><%-- Bloque de botones secundarios --%>
                            <button type="submit" name="accion" value="deshacer" id="btnDeshacerAccion" class="btn-outline" <%= acciones.length == 0 ? "disabled" : "" %>>Deshacer</button><%-- Botón deshacer (deshabilitado si no hay indicaciones) --%>
                            <button type="submit" name="accion" value="guardar_borrador" id="btnGuardarBorrador" class="btn-outline">Guardar borrador</button><%-- Botón guardar borrador --%>
                        </div><%-- Fin del bloque --%>
                        <button type="submit" name="accion" value="finalizar" id="btnFinalizarConsulta" class="btn-azul">Finalizar y enviar a farmacia</button><%-- Botón para finalizar la consulta --%>
                    </div><%-- Fin de la fila --%>
                </form><%-- Fin del formulario --%>
            <% } %><%-- Fin del if --%>
        </section><%-- Fin de la columna derecha --%>
    </div><%-- Fin de las columnas --%>
</main><%-- Fin del contenedor principal --%>
