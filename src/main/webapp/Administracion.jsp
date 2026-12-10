<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ page import="mx.edu.utez.int_nelida.SigouamStore" %>
<%@ page import="mx.edu.utez.int_nelida.Adicionales.*" %>
<%-- Preparación de datos del catálogo de medicamentos --%>
<%
    SigouamStore.inicializar(application);
    Lista<Medicamento> meds = SigouamStore.medicamentos(application);
    int total = meds.tamanio();
    int bajas = 0;
    for (int i = 0; i < total; i++) {
        if (meds.obtener(i).esExistenciaBaja()) {
            bajas++;
        }
    }

    String editId = request.getParameter("edit");
    Medicamento editando = null;
    if (editId != null) {
        try {
            editando = SigouamStore.buscarMedicamentoPorId(application, Integer.parseInt(editId));
        } catch (Exception ignored) {
        }
    }

    String orden = request.getParameter("orden");
    if (orden == null || orden.isEmpty()) {
        orden = "id";
    }
    boolean ascendente = !"desc".equals(request.getParameter("dir"));
    String buscar = request.getParameter("buscar");
    boolean buscando = buscar != null && !buscar.trim().isEmpty();

    Medicamento[] filas;
    if (buscando) {
        filas = SigouamStore.buscarMedicamentosPorPrefijo(application, buscar);
    } else {
        filas = SigouamStore.medicamentosOrdenados(application, orden, ascendente);
    }
    String buscarTexto = buscando ? SigouamStore.escHtml(buscar.trim()) : "";
%>

<main class="contenedor">
    <%-- Encabezado de la sección --%>
    <div class="titulo-seccion">
        <div>
            <small class="verde">● Servicio operativo <span style="color:#64748b; font-weight:normal;">· Catálogo de medicamentos</span></small>
            <h2>Administración</h2>
        </div>
        <span class="pill-info">Medicamentos</span>
    </div>

    <%-- Tarjetas de resumen --%>
    <div id="resumenMedicamentos" class="fila-space gap" style="margin-bottom: 20px;">
        <div class="tarjeta" style="flex: 1;">
            <div class="fila-space">
                <small style="color: #64748b;">Medicamentos</small>
            </div>
            <h2 style="margin: 6px 0;"><%= total %></h2>
        </div>
        <div class="tarjeta" style="flex: 1;">
            <div class="fila-space">
                <small style="color: #64748b;">En espera (triage)</small>
            </div>
            <h2 style="margin: 6px 0;"><%= SigouamStore.colaTriage(application).tamanio() %></h2>
        </div>
        <div class="tarjeta" style="flex: 1;">
            <div class="fila-space">
                <small style="color: #64748b;">Recetas pendientes</small>
            </div>
            <h2 style="margin: 6px 0;"><%= SigouamStore.colaFarmacia(application).tamanio() %></h2>
        </div>
        <div class="tarjeta" style="flex: 1;">
            <div class="fila-space">
                <small style="color: #64748b;">Atendidos hoy</small>
            </div>
            <h2 style="margin: 6px 0;"><%= SigouamStore.atendidosDia(application) %></h2>
        </div>
    </div>

    <div class="columnas">
        <%-- Columna derecha en DOM: tabla de medicamentos --%>
        <section id="tablaMedicamentos" class="tarjeta col-der">
            <div class="sub-tabs">
                <button class="sub-tab activo" type="button">Medicamentos</button>
            </div>

            <div class="fila-space gap" style="margin-top:15px; align-items:flex-end;">
                <form method="get" action="index.jsp" id="formBuscarCatalogo"
                      class="fila-space gap" style="flex:1; align-items:flex-end;">
                    <input type="hidden" name="vista" value="admin">
                    <div style="flex:1;">
                        <label>Buscar por nombre</label>
                        <input type="text" name="buscar"
                               value="<%= buscarTexto %>"
                               placeholder="Ej. para, atorva...">
                    </div>
                    <button type="submit" class="btn-azul">Buscar</button>
                    <a id="limpiarBusqueda"
                       href="index.jsp?vista=admin"
                       class="btn-outline"
                       style="text-decoration:none;padding:8px 12px;border-radius: 6px;display:<%= buscando ? "inline-block" : "none" %>;">
                        Limpiar
                    </a>
                </form>

                <form method="get" action="index.jsp" id="formOrden"
                      class="fila-space gap" style="align-items:flex-end;">
                    <input type="hidden" name="vista" value="admin">
                    <div>
                        <label>Ordenar por</label>
                        <select name="orden">
                            <option value="id" <%= "id".equals(orden) ? "selected" : "" %>>ID</option>
                            <option value="nombre" <%= "nombre".equals(orden) ? "selected" : "" %>>Nombre</option>
                            <option value="cantidad" <%= "cantidad".equals(orden) ? "selected" : "" %>>Cantidad</option>
                            <option value="caducidad" <%= "caducidad".equals(orden) ? "selected" : "" %>>Caducidad</option>
                        </select>
                    </div>
                    <div>
                        <label>&nbsp;</label>
                        <select name="dir">
                            <option value="asc" <%= ascendente ? "selected" : "" %>>Ascendente</option>
                            <option value="desc" <%= !ascendente ? "selected" : "" %>>Descendente</option>
                        </select>
                    </div>
                </form>
            </div>

            <% if (buscando) { %>
                <div class="dato-box" style="margin-top:10px; font-size: 12px;">
                    <%= filas.length %> resultado(s) para "<strong><%= buscarTexto %></strong>" · catálogo ordenado por nombre con Merge Sort y buscado con búsqueda binaria
                </div>
            <% } %>

            <div class="fila-tabla encabezado-tabla" style="margin-top:15px;">
                <span style="width: 8%;">ID</span>
                <span style="width: 28%;">NOMBRE</span>
                <span style="width: 18%;">CATEGORÍA</span>
                <span style="width: 14%; text-align:center;">CANTIDAD</span>
                <span style="width: 16%;">CADUCIDAD</span>
                <span style="width: 16%; text-align: right;">ACCIONES</span>
            </div>

            <div class="lista-pacientes" id="resultadosCatalogo">
                <% if (total == 0) { %>
                    <div class="dato-box">No hay medicamentos. Agrega el primero.</div>
                <% } else if (filas.length == 0) { %>
                    <div class="dato-box">Ningún medicamento empieza con ese texto.</div>
                <% } %>
                <%
                    for (int i = 0; i < filas.length; i++) {
                        Medicamento m = filas[i];
                %>
                    <div class="paciente fila-tabla <%= m.esExistenciaBaja() ? "fila-alerta" : "" %>">
                        <span style="width: 8%; color:#64748b;">#<%= m.getId() %></span>
                        <strong style="width: 28%;"><%= SigouamStore.escHtml(m.getNombre()) %></strong>
                        <span style="width: 18%;"><%= SigouamStore.escHtml(m.getCategoria()) %></span>
                        <span style="width: 14%; text-align:center;">
                            <strong><%= m.getCantidad() %></strong>
                            <% if (m.esExistenciaBaja()) { %>
                                <span class="tag media">BAJA</span>
                            <% } %>
                        </span>
                        <span style="width: 16%;"><%= SigouamStore.escHtml(m.getCaducidad()) %></span>
                        <div style="width: 16%; text-align: right;">
                            <a class="btn-mini link-editar-medicamento" href="index.jsp?vista=admin&edit=<%= m.getId() %>">✏️</a>
                            <form method="post" action="medicamento"
                                  class="formEliminarMedicamento"
                                  style="display:inline;">
                                <input type="hidden" name="accion" value="eliminar">
                                <input type="hidden" name="id" value="<%= m.getId() %>">
                                <button type="submit" class="btn-mini rojo">🗑</button>
                            </form>
                        </div>
                    </div>
                <% } %>
            </div>

            <div class="fila-space" style="margin-top: 15px;">
                <a href="index.jsp?vista=farmacia&inv=1" class="btn-outline" style="border-radius: 6px;text-decoration:none;padding:8px 12px;">Ver en Farmacia</a>
            </div>
        </section>

        <%-- Columna del formulario de medicamentos --%>
        <section class="tarjeta col-izq">
            <h3 id="tituloFormulario">
                <%= editando != null ? "Editar medicamento #" + editando.getId() : "Nuevo medicamento" %>
            </h3>
            <small>Registro del catálogo para farmacia</small>

            <form method="post" action="medicamento" id="formMedicamento">
                <input type="hidden" name="accion" value="<%= editando != null ? "actualizar" : "crear" %>">
                <% if (editando != null) { %>
                    <input type="hidden" name="id" value="<%= editando.getId() %>">
                <% } %>

                <label><strong>Nombre</strong></label>
                <input type="text" name="nombre" required
                       value="<%= editando != null ? SigouamStore.escHtml(editando.getNombre()) : "" %>"
                       placeholder="Nombre del medicamento">

                <div class="fila-space gap">
                    <div style="flex: 1;">
                        <label>Cantidad</label>
                        <input type="number" name="cantidad" min="0" required
                               value="<%= editando != null ? editando.getCantidad() : "0" %>">
                    </div>
                    <div style="flex: 1;">
                        <label>Categoría</label>
                        <input type="text" name="categoria"
                               value="<%= editando != null ? SigouamStore.escHtml(editando.getCategoria()) : "" %>"
                               placeholder="Analgésico, etc.">
                    </div>
                </div>

                <label>Caducidad</label>
                <input type="text" name="caducidad"
                       value="<%= editando != null ? SigouamStore.escHtml(editando.getCaducidad()) : "" %>"
                       placeholder="AAAA-MM-DD">

                <div class="dato-box" style="margin: 12px 0; font-size: 11px; color: #475569;">
                    Existencia ≤ 50 se marca como baja en Farmacia.
                </div>

                <div class="fila-botones">
                    <% if (editando != null) { %>
                        <a id="cancelarEdicion" href="index.jsp?vista=admin" class="btn-outline" style="text-decoration:none;padding:10px 14px;">Cancelar</a>
                    <% } %>
                    <button type="submit" id="botonGuardar" class="btn-azul">
                        <%= editando != null ? "Guardar cambios" : "Guardar medicamento" %>
                    </button>
                </div>
            </form>

            <%
                String errorMedicamento = (String) session.getAttribute("errorMedicamento");
                session.removeAttribute("errorMedicamento");
            %>

            <% if (errorMedicamento != null) { %>
                <div class="mensaje-error fila-botones">
                    <%= SigouamStore.escHtml(errorMedicamento) %>
                </div>
            <% } %>

            <div id="mensajeMedicamento" style="display: none; margin-top: 20px"></div>
        </section>
    </div>
</main>
