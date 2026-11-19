<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ page import="mx.edu.utez.int_nelida.SigouamStore" %>
<%@ page import="mx.edu.utez.int_nelida.Adicionales.*" %>
<%
    SigouamStore.inicializar(application);
    ColaPrioridad cola = SigouamStore.colaTriage(application);
    Paciente[] espera = cola.aArreglo();
    Paciente enAtencion = SigouamStore.pacienteEnAtencion(application);
    Consulta borrador = SigouamStore.consultaBorrador(application);
    Pila<AccionClinica> pilaAcciones = SigouamStore.deshacer(application);
    AccionClinica[] acciones = pilaAcciones.aArregloCronologico(new AccionClinica[0]);
    Lista<Medicamento> meds = SigouamStore.medicamentos(application);
%>

<main class="contenedor">

    <div class="titulo-seccion">
        <div>
            <small class="verde">● Servicio operativo</small>
            <h2>Panel de atención de urgencias</h2>
        </div>
        <span class="pill-info"><%= cola.tamanio() %> pacientes en espera · <%= enAtencion != null ? "En consulta" : "Sin paciente" %></span>
    </div>

    <div class="columnas">

        <section class="tarjeta col-izq">
            <div class="fila-space">
                <h3>Pacientes en espera</h3>
                <span class="circulo-azul"><%= cola.tamanio() %></span>
            </div>
            <small>Ordenados por prioridad clínica (solo lectura)</small>

            <div class="lista-pacientes">
                <% if (espera.length == 0) { %>
                    <div class="dato-box">Cola vacía. Registra pacientes en Triage.</div>
                <% } %>
                <% for (int i = 0; i < espera.length; i++) {
                    Paciente p = espera[i];
                %>
                <div class="paciente <%= i == 0 ? "seleccionado" : "" %>">
                    <div class="avatar <%= i == 0 ? "azul" : "" %>"><%= p.getIniciales() %></div>
                    <div class="info">
                        <strong>#<%= p.getId() %> <%= p.getNombre_o_curp() %></strong>
                        <p><%= p.getMotivo() %></p>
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

        <section class="tarjeta col-der">
            <% if (enAtencion == null) { %>
                <h3>Paciente en atención</h3>
                <div class="dato-box" style="margin-top:12px;">
                    No hay paciente en consulta. Llama al siguiente desde Triage.
                </div>
            <% } else { %>
            <div class="fila-space">
                <div>
                    <h3>Paciente en atención</h3>
                    <small>Consulta activa · ID #<%= enAtencion.getId() %></small>
                </div>
                <span class="pill-info"><%= enAtencion.getConsultorio() != null ? enAtencion.getConsultorio() : "Consultorio" %></span>
            </div>

            <div class="banner-paciente">
                <div class="avatar azul grande"><%= enAtencion.getIniciales() %></div>
                <div>
                    <strong><%= enAtencion.getNombre_o_curp() %></strong><br>
                    <small><%= enAtencion.getGenero() %> · Motivo: <%= enAtencion.getMotivo() %></small>
                </div>
                <div><small>EDAD</small><br><strong><%= enAtencion.getEdad() %> años</strong></div>
                <div><small>ALERGIAS</small><br><strong><%= enAtencion.getAlergias() %></strong></div>
                <div><small>TRIAGE</small><br><strong>Prioridad <%= enAtencion.getPrioridadTexto().toLowerCase() %></strong></div>
                <span class="tag <%= enAtencion.getPrioridadClase() %>"><%= enAtencion.getPrioridadTexto() %></span>
            </div>

            <form method="post" action="consultorio">
                <div class="sub-columnas">

                    <div class="caja-interna">
                        <div class="fila-space">
                            <h4>Evaluación clínica</h4>
                            <span class="tag baja">BORRADOR</span>
                        </div>

                        <label>Sintomatología</label>
                        <textarea name="sintomas" rows="2" placeholder="Síntomas"><%= borrador != null && borrador.getSintomas() != null ? borrador.getSintomas() : "" %></textarea>

                        <label>Signos vitales</label>
                        <input type="text" name="signos" placeholder="PA / FC / Temp"
                               value="<%= borrador != null && borrador.getSignosVitales() != null ? borrador.getSignosVitales() : "" %>">

                        <label>Impresión diagnóstica</label>
                        <textarea name="impresion" rows="2" placeholder="Impresión"><%= borrador != null && borrador.getImpresionDiagnostica() != null ? borrador.getImpresionDiagnostica() : "" %></textarea>

                        <div class="fila-space gap">
                            <div style="flex:1;">
                                <label>Antecedentes</label>
                                <textarea name="antecedentes" rows="2"><%= borrador != null && borrador.getAntecedentes() != null ? borrador.getAntecedentes() : "" %></textarea>
                            </div>
                            <div style="flex:1;">
                                <label>Observaciones</label>
                                <textarea name="observaciones" rows="2"><%= borrador != null && borrador.getObservaciones() != null ? borrador.getObservaciones() : "" %></textarea>
                            </div>
                        </div>
                    </div>

                    <div class="caja-interna">
                        <h4>Diagnóstico y receta (pila E3)</h4>

                        <% if (acciones.length == 0) { %>
                            <div class="dato-box">Sin acciones. Usa el formulario para hacer push().</div>
                        <% } %>
                        <% for (int i = 0; i < acciones.length; i++) {
                            AccionClinica a = acciones[i];
                        %>
                        <div class="item-receta">
                            <span class="num"><%= i + 1 %></span>
                            <div>
                                <strong><%= a.getDescripcion() %></strong><br>
                                <small><%= a.getTipo() %>
                                    <% if (a.esMedicamento()) { %>
                                        · <%= a.getDosis() %> · <%= a.getFrecuencia() %> · x<%= a.getCantidad() %>
                                    <% } %>
                                    · <%= a.getHoraTexto() %>
                                </small>
                            </div>
                        </div>
                        <% } %>

                        <hr>
                        <label>Nueva indicación</label>
                        <select name="tipo">
                            <option value="medicamento">Medicamento</option>
                            <option value="diagnostico">Diagnóstico</option>
                            <option value="estudio">Estudio</option>
                        </select>
                        <input type="text" name="descripcion" list="lista-meds" placeholder="Descripción / medicamento" style="margin-top:8px;">
                        <datalist id="lista-meds">
                            <% for (int i = 0; i < meds.tamanio(); i++) { %>
                                <option value="<%= meds.obtener(i).getNombre() %>"></option>
                            <% } %>
                        </datalist>
                        <div class="fila-space gap" style="margin-top: 8px;">
                            <input type="text" name="dosis" placeholder="Dosis">
                            <input type="text" name="frecuencia" placeholder="Frecuencia">
                            <input type="number" name="cantidad" min="1" value="1" placeholder="Cant.">
                        </div>
                        <button type="submit" name="accion" value="agregar_accion" class="btn-outline full" style="margin-top:10px;">
                            + Añadir (push)
                        </button>
                    </div>
                </div>

                <div class="fila-space" style="margin-top: 15px;">
                    <div>
                        <button type="submit" name="accion" value="deshacer" class="btn-outline" <%= acciones.length == 0 ? "disabled" : "" %>>Deshacer (pop)</button>
                        <button type="submit" name="accion" value="guardar_borrador" class="btn-outline">Guardar borrador</button>
                    </div>
                    <button type="submit" name="accion" value="finalizar" class="btn-azul">Finalizar y enviar a farmacia</button>
                </div>
            </form>
            <% } %>
        </section>
    </div>
</main>
