<%@ page contentType="text/html;charset=UTF-8" language="java" %><%-- Página HTML en UTF-8 escrita con Java --%>
<%@ page import="mx.edu.utez.int_nelida.SigouamStore" %><%-- Importa el almacén de datos en memoria --%>
<%@ page import="mx.edu.utez.int_nelida.Adicionales.*" %><%-- Importa modelos y estructuras propias --%>
<% // Bloque Java que prepara los datos de la página
    SigouamStore.inicializar(application); // Asegura que las estructuras existan
    ColaPrioridad cola = SigouamStore.colaTriage(application); // Obtiene la cola de triage
    Paciente[] espera = cola.aArreglo(); // Pacientes en espera en orden de atención
    Paciente enAtencion = SigouamStore.pacienteEnAtencion(application); // Paciente en consulta (o null)
    Consulta borrador = SigouamStore.consultaBorrador(application); // Consulta en curso (o null)
    Pila<AccionClinica> pilaAcciones = SigouamStore.deshacer(application); // Pila de acciones clínicas
    AccionClinica[] acciones = pilaAcciones.aArregloCronologico(new AccionClinica[0]); // Acciones en orden de registro
    Lista<Medicamento> meds = SigouamStore.medicamentos(application); // Catálogo para sugerencias
%><%-- Fin del bloque Java --%>

<main class="contenedor"><%-- Contenedor principal de la vista --%>

    <div class="titulo-seccion"><%-- Encabezado de la sección --%>
        <div><%-- Bloque de títulos --%>
            <small class="verde">● Servicio operativo</small><%-- Estado del servicio --%>
            <h2>Panel de atención de urgencias</h2><%-- Título de la vista --%>
        </div><%-- Fin del bloque de títulos --%>
        <span class="pill-info"><%= cola.tamanio() %> pacientes en espera · <%= enAtencion != null ? "En consulta" : "Sin paciente" %></span><%-- Resumen de espera y estado --%>
    </div><%-- Fin del encabezado --%>

    <div class="columnas"><%-- Contenedor de dos columnas --%>

        <section class="tarjeta col-izq"><%-- Columna izquierda: pacientes en espera --%>
            <div class="fila-space"><%-- Fila del título --%>
                <h3>Pacientes en espera</h3><%-- Título de la tarjeta --%>
                <span class="circulo-azul"><%= cola.tamanio() %></span><%-- Contador de pacientes --%>
            </div><%-- Fin de la fila del título --%>
            <small>Ordenados por prioridad clínica</small><%-- Descripción --%>

            <div class="lista-pacientes"><%-- Lista de pacientes --%>
                <% if (espera.length == 0) { %><%-- Si no hay pacientes --%>
                    <div class="dato-box">Cola vacía. Registra pacientes en Triage.</div><%-- Mensaje de vacío --%>
                <% } %><%-- Fin del if --%>
                <% for (int i = 0; i < espera.length; i++) { // Recorre cada paciente en espera
                    Paciente p = espera[i]; // Paciente actual
                %><%-- Fin del bloque Java --%>
                <div class="paciente <%= i == 0 ? "seleccionado" : "" %>"><%-- Fila del paciente; el primero se resalta --%>
                    <div class="avatar <%= i == 0 ? "azul" : "" %>"><%= p.getIniciales() %></div><%-- Avatar con iniciales --%>
                    <div class="info"><%-- Bloque de información --%>
                        <strong>#<%= p.getId() %> <%= p.getNombre_o_curp() %></strong><%-- Id y nombre --%>
                        <p><%= p.getMotivo() %></p><%-- Motivo de consulta --%>
                    </div><%-- Fin del bloque de información --%>
                    <span class="tag <%= p.getPrioridadClase() %>"><%= p.getPrioridadTexto() %></span><%-- Etiqueta de prioridad --%>
                </div><%-- Fin de la fila --%>
                <% } %><%-- Fin del for --%>
            </div><%-- Fin de la lista --%>

            <hr><%-- Línea separadora --%>
            <small>Para llamar al siguiente paciente usa Triage → “Llamar siguiente”.</small><%-- Instrucción --%>
            <div class="fila-botones" style="margin-top:10px;"><%-- Fila de botones --%>
                <a href="index.jsp?vista=triage" class="btn-azul" style="text-decoration:none;padding:10px 14px;">Ir a Triage</a><%-- Enlace a Triage --%>
            </div><%-- Fin de la fila de botones --%>
        </section><%-- Fin de la columna izquierda --%>

        <section class="tarjeta col-der"><%-- Columna derecha: consulta activa --%>
            <% if (enAtencion == null) { %><%-- Si no hay paciente en consulta --%>
                <h3>Paciente en atención</h3><%-- Título --%>
                <div class="dato-box" style="margin-top:12px;"><%-- Caja de aviso --%>
                    No hay paciente en consulta. Llama al siguiente desde Triage.<%-- Mensaje de vacío --%>
                </div><%-- Fin de la caja --%>
            <% } else { %><%-- Si hay paciente en consulta --%>
            <div class="fila-space"><%-- Fila del título --%>
                <div><%-- Bloque de títulos --%>
                    <h3>Paciente en atención</h3><%-- Título --%>
                    <small>Consulta activa · ID #<%= enAtencion.getId() %></small><%-- Id del paciente --%>
                </div><%-- Fin del bloque de títulos --%>
                <span class="pill-info"><%= enAtencion.getConsultorio() != null ? enAtencion.getConsultorio() : "Consultorio" %></span><%-- Consultorio asignado --%>
            </div><%-- Fin de la fila del título --%>

            <div class="banner-paciente"><%-- Banner con datos del paciente --%>
                <div class="avatar azul grande"><%= enAtencion.getIniciales() %></div><%-- Avatar con iniciales --%>
                <div><%-- Bloque de nombre y motivo --%>
                    <strong><%= enAtencion.getNombre_o_curp() %></strong><br><%-- Nombre del paciente --%>
                    <small><%= enAtencion.getGenero() %> · Motivo: <%= enAtencion.getMotivo() %></small><%-- Género y motivo --%>
                </div><%-- Fin del bloque --%>
                <div><small>EDAD</small><br><strong><%= enAtencion.getEdad() %> años</strong></div><%-- Edad --%>
                <div><small>ALERGIAS</small><br><strong><%= enAtencion.getAlergias() %></strong></div><%-- Alergias --%>
                <div><small>TRIAGE</small><br><strong>Prioridad <%= enAtencion.getPrioridadTexto().toLowerCase() %></strong></div><%-- Prioridad en texto --%>
                <span class="tag <%= enAtencion.getPrioridadClase() %>"><%= enAtencion.getPrioridadTexto() %></span><%-- Etiqueta de prioridad --%>
            </div><%-- Fin del banner --%>

            <form method="post" action="consultorio"><%-- Formulario que envía a ConsultorioServlet --%>
                <div class="sub-columnas"><%-- Dos columnas internas --%>

                    <div class="caja-interna"><%-- Caja de evaluación clínica --%>
                        <div class="fila-space"><%-- Fila del título --%>
                            <h4>Evaluación clínica</h4><%-- Título --%>
                            <span class="tag baja">BORRADOR</span><%-- Indicador de borrador --%>
                        </div><%-- Fin de la fila --%>

                        <label>Sintomatología</label><%-- Etiqueta de síntomas --%>
                        <textarea name="sintomas" rows="2" placeholder="Síntomas"><%= borrador != null && borrador.getSintomas() != null ? borrador.getSintomas() : "" %></textarea><%-- Síntomas (precargados del borrador) --%>

                        <label>Signos vitales</label><%-- Etiqueta de signos --%>
                        <input type="text" name="signos" placeholder="PA / FC / Temp"<%-- Campo de signos vitales --%>
                               value="<%= borrador != null && borrador.getSignosVitales() != null ? borrador.getSignosVitales() : "" %>"><%-- Precarga signos del borrador --%>

                        <label>Impresión diagnóstica</label><%-- Etiqueta de impresión --%>
                        <textarea name="impresion" rows="2" placeholder="Impresión"><%= borrador != null && borrador.getImpresionDiagnostica() != null ? borrador.getImpresionDiagnostica() : "" %></textarea><%-- Impresión diagnóstica (precargada) --%>

                        <div class="fila-space gap"><%-- Fila con dos campos --%>
                            <div style="flex:1;"><%-- Columna de antecedentes --%>
                                <label>Antecedentes</label><%-- Etiqueta --%>
                                <textarea name="antecedentes" rows="2"><%= borrador != null && borrador.getAntecedentes() != null ? borrador.getAntecedentes() : "" %></textarea><%-- Antecedentes (precargados) --%>
                            </div><%-- Fin de la columna --%>
                            <div style="flex:1;"><%-- Columna de observaciones --%>
                                <label>Observaciones</label><%-- Etiqueta --%>
                                <textarea name="observaciones" rows="2"><%= borrador != null && borrador.getObservaciones() != null ? borrador.getObservaciones() : "" %></textarea><%-- Observaciones (precargadas) --%>
                            </div><%-- Fin de la columna --%>
                        </div><%-- Fin de la fila --%>
                    </div><%-- Fin de la caja de evaluación --%>

                    <div class="caja-interna"><%-- Caja de diagnóstico y receta --%>
                        <h4>Diagnóstico y receta (pila E3)</h4><%-- Título --%>

                        <% if (acciones.length == 0) { %><%-- Si no hay acciones --%>
                            <div class="dato-box">Sin acciones. Usa el formulario para hacer push().</div><%-- Mensaje de vacío --%>
                        <% } %><%-- Fin del if --%>
                        <% for (int i = 0; i < acciones.length; i++) { // Recorre cada acción registrada
                            AccionClinica a = acciones[i]; // Acción actual
                        %><%-- Fin del bloque Java --%>
                        <div class="item-receta"><%-- Fila de la acción --%>
                            <span class="num"><%= i + 1 %></span><%-- Número de la acción --%>
                            <div><%-- Bloque de texto --%>
                                <strong><%= a.getDescripcion() %></strong><br><%-- Descripción --%>
                                <small><%= a.getTipo() %><%-- Tipo de acción --%>
                                    <% if (a.esMedicamento()) { %><%-- Si es medicamento --%>
                                        · <%= a.getDosis() %> · <%= a.getFrecuencia() %> · x<%= a.getCantidad() %><%-- Dosis, frecuencia y cantidad --%>
                                    <% } %><%-- Fin del if --%>
                                    · <%= a.getHoraTexto() %><%-- Hora de registro --%>
                                </small><%-- Fin del texto pequeño --%>
                            </div><%-- Fin del bloque de texto --%>
                        </div><%-- Fin de la fila --%>
                        <% } %><%-- Fin del for --%>

                        <hr><%-- Línea separadora --%>
                        <label>Nueva indicación</label><%-- Etiqueta --%>
                        <select name="tipo"><%-- Tipo de acción a agregar --%>
                            <option value="medicamento">Medicamento</option><%-- Opción medicamento --%>
                            <option value="diagnostico">Diagnóstico</option><%-- Opción diagnóstico --%>
                            <option value="estudio">Estudio</option><%-- Opción estudio --%>
                        </select><%-- Fin de la lista --%>
                        <input type="text" name="descripcion" list="lista-meds" placeholder="Descripción / medicamento" style="margin-top:8px;"><%-- Descripción con sugerencias --%>
                        <datalist id="lista-meds"><%-- Lista de sugerencias de medicamentos --%>
                            <% for (int i = 0; i < meds.tamanio(); i++) { %><%-- Recorre el catálogo --%>
                                <option value="<%= meds.obtener(i).getNombre() %>"></option><%-- Sugerencia con el nombre del medicamento --%>
                            <% } %><%-- Fin del for --%>
                        </datalist><%-- Fin de las sugerencias --%>
                        <div class="fila-space gap" style="margin-top: 8px;"><%-- Fila de dosis, frecuencia y cantidad --%>
                            <input type="text" name="dosis" placeholder="Dosis"><%-- Campo de dosis --%>
                            <input type="text" name="frecuencia" placeholder="Frecuencia"><%-- Campo de frecuencia --%>
                            <input type="number" name="cantidad" min="1" value="1" placeholder="Cant."><%-- Campo de cantidad (mínimo 1) --%>
                        </div><%-- Fin de la fila --%>
                        <button type="submit" name="accion" value="agregar_accion" class="btn-outline full" style="margin-top:10px;"><%-- Envía accion=agregar_accion --%>
                            + Añadir (push)<%-- Texto del botón --%>
                        </button><%-- Fin del botón --%>
                    </div><%-- Fin de la caja de receta --%>
                </div><%-- Fin de las sub-columnas --%>

                <div class="fila-space" style="margin-top: 15px;"><%-- Fila de botones finales --%>
                    <div><%-- Grupo de botones secundarios --%>
                        <button type="submit" name="accion" value="deshacer" class="btn-outline" <%= acciones.length == 0 ? "disabled" : "" %>>Deshacer</button><%-- Quita la última acción (desactivado si no hay) --%>
                        <button type="submit" name="accion" value="guardar_borrador" class="btn-outline">Guardar borrador</button><%-- Guarda sin finalizar --%>
                    </div><%-- Fin del grupo --%>
                    <button type="submit" name="accion" value="finalizar" class="btn-azul">Finalizar y enviar a farmacia</button><%-- Cierra la consulta y genera receta --%>
                </div><%-- Fin de la fila --%>
            </form><%-- Fin del formulario --%>
            <% } %><%-- Fin del if/else de paciente en atención --%>
        </section><%-- Fin de la columna derecha --%>
    </div><%-- Fin de las columnas --%>
</main><%-- Fin del contenedor principal --%>
