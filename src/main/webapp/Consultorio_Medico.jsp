<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ page import="mx.edu.utez.int_nelida.SigouamStore" %>
<%@ page import="mx.edu.utez.int_nelida.Adicionales.*" %>
<%-- Preparación de datos del consultorio --%>
<%
    SigouamStore.inicializar(application);
    ColaPrioridad cola = SigouamStore.colaTriage(application);
    Paciente[] espera = cola.aArreglo();
    Paciente enAtencion = SigouamStore.pacienteEnAtencion(application);
    Consulta borrador = SigouamStore.consultaBorrador(application);
    Pila<AccionClinica> pilaAcciones = SigouamStore.deshacer(application);
    AccionClinica[] acciones = pilaAcciones.aArregloCronologico(new AccionClinica[0]);
    Medicamento[] medsDisponibles = SigouamStore.medicamentosDisponibles(application);
    String errorConsultorio = (String) session.getAttribute("errorConsultorio");
    session.removeAttribute("errorConsultorio");
%>

<main class="contenedor">
    <%-- Encabezado de la sección --%>
    <div class="titulo-seccion">
        <div>
            <small class="verde">● Servicio operativo</small>
            <h2>Panel de atención de urgencias</h2>
        </div>
        <span class="pill-info"><%= cola.tamanio() %> pacientes en espera · <%= enAtencion != null ? "En consulta" : "Sin paciente" %></span>
    </div>

    <div class="columnas">
        <%-- Columna izquierda: pacientes en espera --%>
        <section class="tarjeta col-izq">
            <div class="fila-space">
                <h3>Pacientes en espera</h3>
                <span class="circulo-azul"><%= cola.tamanio() %></span>
            </div>
            <small>Ordenados por prioridad clínica</small>

            <div class="lista-pacientes">
                <% if (espera.length == 0) { %>
                    <div class="dato-box">Cola vacía. Registra pacientes en Triage.</div>
                <% } %>
                <%
                    for (int i = 0; i < espera.length; i++) {
                        Paciente p = espera[i];
                %>
                    <div class="paciente <%= i == 0 ? "seleccionado" : "" %>">
                        <div class="avatar <%= i == 0 ? "azul" : "" %>"><%= SigouamStore.escHtml(p.getIniciales()) %></div>
                        <div class="info">
                            <strong>#<%= p.getId() %> <%= SigouamStore.escHtml(p.getNombre_o_curp()) %></strong>
                            <p><%= SigouamStore.escHtml(p.getMotivo()) %></p>
                        </div>
                        <span class="tag <%= p.getPrioridadClase() %>"><%= p.getPrioridadTexto() %></span>
                    </div>
                <% } %>
            </div>

            <hr>
            <small>Para llamar al siguiente paciente usa Triage → “Llamar siguiente”.</small>
            <div class="fila-botones" style="margin-top:10px;">
                <a href="index.jsp?vista=triage" class="btn-azul" style="text-decoration:none;padding:10px 14px;">Ir a Triage</a>
            </div>
        </section>

        <%-- Columna derecha: paciente en atención --%>
        <section class="tarjeta col-der" id="cardPacienteAtencion">
            <% if (enAtencion == null) { %>
                <h3>Paciente en atención</h3>
                <div id="mensajeConsultorio" style="display:none; margin-top:12px; margin-bottom:0;"></div>
                <div class="dato-box" style="margin-top:12px;">
                    No hay paciente en consulta. Llama al siguiente desde Triage.
                </div>
                <div class="fila-botones" style="margin-top:12px;">
                    <a href="index.jsp?vista=triage" class="btn-azul" style="text-decoration:none;padding:10px 14px;text-align:center;">Ir a Triage</a>
                    <a href="index.jsp?vista=historial" class="btn-outline" style="text-decoration:none;padding:10px 14px;text-align:center;">Ver Historial</a>
                </div>
            <% } else { %>
                <div class="fila-space">
                    <div>
                        <h3>Paciente en atención</h3>
                        <small>Consulta activa · ID #<%= enAtencion.getId() %></small>
                    </div>
                    <span class="pill-info"><%= SigouamStore.escHtml(enAtencion.getConsultorio() != null ? enAtencion.getConsultorio() : "Consultorio") %></span>
                </div>

                <%-- Banner con datos del paciente --%>
                <div class="banner-paciente">
                    <div class="avatar azul grande"><%= SigouamStore.escHtml(enAtencion.getIniciales()) %></div>
                    <div>
                        <strong><%= SigouamStore.escHtml(enAtencion.getNombre_o_curp()) %></strong><br>
                        <small><%= SigouamStore.escHtml(enAtencion.getGenero()) %> · Motivo: <%= SigouamStore.escHtml(enAtencion.getMotivo()) %></small>
                    </div>
                    <div><small>EDAD</small><br><strong><%= enAtencion.getEdad() %> años</strong></div>
                    <%--<div><small>ALERGIAS</small><br><strong><%= SigouamStore.escHtml(enAtencion.getAlergias()) %></strong></div>--%>
                    <div><small>TRIAGE</small><br><strong>Prioridad <%= enAtencion.getPrioridadTexto().toLowerCase() %></strong></div>
                    <span class="tag <%= enAtencion.getPrioridadClase() %>"><%= enAtencion.getPrioridadTexto() %></span>
                </div>

                <%-- Formulario principal de consulta --%>
                <form method="post" action="consultorio" id="formConsultorio" novalidate>
                    <div class="sub-columnas">
                        <%-- Card de evaluación clínica --%>
                        <div class="caja-interna">
                            <div class="fila-space">
                                <h4>Evaluación clínica</h4>
                                <span class="tag baja">BORRADOR</span>
                            </div>

                            <label for="inputSintomas">Sintomatología</label>
                            <textarea name="sintomas" id="inputSintomas" rows="2" placeholder="Síntomas"><%= SigouamStore.escHtml(borrador != null && borrador.getSintomas() != null ? borrador.getSintomas() : "") %></textarea>

                            <label for="inputSignos">Signos vitales</label>
                            <input type="text" name="signos" id="inputSignos" placeholder="PA / FC / Temp"
                                   value="<%= SigouamStore.escHtml(borrador != null && borrador.getSignosVitales() != null ? borrador.getSignosVitales() : "") %>">

                            <div class="fila-space gap">
                                <div style="flex:1;">
                                    <label for="inputAntecedentes">Antecedentes</label>
                                    <textarea name="antecedentes" id="inputAntecedentes" rows="2"><%= SigouamStore.escHtml(borrador != null && borrador.getAntecedentes() != null ? borrador.getAntecedentes() : "") %></textarea>
                                </div>
                                <div style="flex:1;">
                                    <label for="inputObservaciones">Observaciones <span style="color:#64748b;font-weight:normal;">(Opcional)</span></label>
                                    <textarea name="observaciones" id="inputObservaciones" rows="2"><%= SigouamStore.escHtml(borrador != null && borrador.getObservaciones() != null ? borrador.getObservaciones() : "") %></textarea>
                                </div>
                            </div>
                        </div>

                        <%-- Card de diagnóstico y receta --%>
                        <div class="caja-interna">
                            <h4>Diagnóstico y receta</h4>

                            <div id="listaAccionesConsultorio" style="margin-top: 15px">
                                <% if (acciones.length == 0) { %>
                                    <div class="dato-box">Sin acciones.</div>
                                <% } %>
                                <%
                                    for (int i = 0; i < acciones.length; i++) {
                                        AccionClinica a = acciones[i];
                                %>
                                    <div class="item-receta">
                                        <span class="num"><%= i + 1 %></span>
                                        <div>
                                            <strong><%= SigouamStore.escHtml(a.getDescripcion()) %></strong><br>
                                            <small><%= SigouamStore.escHtml(a.getTipo()) %>
                                                <% if (a.esMedicamento()) { %>
                                                    · <%= SigouamStore.escHtml(a.getDosis()) %> · <%= SigouamStore.escHtml(a.getFrecuencia()) %> · x<%= a.getCantidad() %>
                                                <% } %>
                                                · <%= a.getHoraTexto() %>
                                            </small>
                                        </div>
                                    </div>
                                <% } %>
                            </div>

                            <hr>
                            <label for="selectTipoIndicacion">Nueva indicación</label>
                            <select name="tipo" id="selectTipoIndicacion">
                                <option value="medicamento">Medicamento</option>
                                <option value="diagnostico">Diagnóstico</option>
                                <option value="estudio">Estudio</option>
                            </select>

                            <%-- Campos para medicamento --%>
                            <div id="camposMedicamento">
                                <select name="medicamentoId" id="selectMedicamento" style="margin-top:8px;">
                                    <% if (medsDisponibles.length == 0) { %>
                                        <option value="">Sin medicamentos con existencias disponibles</option>
                                    <% } else { %>
                                        <option value="">Seleccionar medicamento...</option>
                                        <%
                                            for (int i = 0; i < medsDisponibles.length; i++) {
                                                Medicamento m = medsDisponibles[i];
                                        %>
                                            <option value="<%= m.getId() %>" data-existencia="<%= m.getCantidad() %>" data-nombre="<%= SigouamStore.escHtml(m.getNombre()) %>"><%= SigouamStore.escHtml(m.getNombre()) %></option>
                                        <% } %>
                                    <% } %>
                                </select>
                                <div class="fila-space gap" style="margin-top: 8px;">
                                    <input type="text" name="dosis" id="inputDosis" placeholder="Dosis">
                                    <input type="text" name="frecuencia" id="inputFrecuencia" placeholder="Frecuencia">
                                    <input type="number" name="cantidad" id="inputCantidad" min="1" step="1" value="1" placeholder="Cant.">
                                </div>
                            </div>

                            <%-- Campo para diagnóstico --%>
                            <div id="camposDiagnostico" style="display:none; margin-top:8px;">
                                <textarea name="diagnosticoTexto" id="inputDiagnostico" rows="2" placeholder="Escribe el diagnóstico"></textarea>
                            </div>

                            <%-- Campo para estudio --%>
                            <div id="camposEstudio" style="display:none; margin-top:8px;">
                                <textarea name="estudioTexto" id="inputEstudio" rows="2" placeholder="Escribe el estudio solicitado"></textarea>
                            </div>

                            <button type="submit" name="accion" value="agregar_accion" id="btnAgregarAccion" class="btn-outline full" style="margin-top:10px;">
                                + Añadir
                            </button>

                            <div id="errorAgregarAccion" class="mensaje-error" style="display:none; margin-top:8px; margin-bottom:0;"></div>
                        </div>
                    </div>

                    <div id="mensajeConsultorio" class="<%= errorConsultorio != null ? "mensaje-error" : "" %>" style="display:<%= errorConsultorio != null ? "block" : "none" %>; margin-top:12px; margin-bottom:0;">
                        <%= errorConsultorio != null ? SigouamStore.escHtml(errorConsultorio) : "" %>
                    </div>

                    <div class="fila-space" style="margin-top: 15px;">
                        <div>
                            <button type="submit" name="accion" value="deshacer" id="btnDeshacerAccion" class="btn-outline" <%= acciones.length == 0 ? "disabled" : "" %>>Deshacer</button>
                            <button type="submit" name="accion" value="guardar_borrador" id="btnGuardarBorrador" class="btn-outline">Guardar borrador</button>
                        </div>
                        <button type="submit" name="accion" value="finalizar" id="btnFinalizarConsulta" class="btn-azul">Finalizar y enviar a farmacia</button>
                    </div>
                </form>
            <% } %>
        </section>
    </div>
</main>
