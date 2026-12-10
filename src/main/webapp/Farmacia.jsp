<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ page import="mx.edu.utez.int_nelida.SigouamStore" %>
<%@ page import="mx.edu.utez.int_nelida.Adicionales.*" %>
<%-- Preparación de datos de farmacia --%>
<%
    SigouamStore.inicializar(application);
    Cola<Receta> cola = SigouamStore.colaFarmacia(application);
    Receta[] pendientes = cola.aArreglo(new Receta[0]);
    Receta actual = cola.estaVacia() ? null : cola.consultarPrimero();
    Lista<Medicamento> inventario = SigouamStore.medicamentos(application);
    boolean mostrarInventario = "1".equals(request.getParameter("inv"));
    int bajas = 0;
    for (int i = 0; i < inventario.tamanio(); i++) {
        if (inventario.obtener(i).esExistenciaBaja()) {
            bajas++;
        }
    }

    String ordenInv = request.getParameter("orden");
    if (ordenInv == null || ordenInv.isEmpty()) {
        ordenInv = "cantidad";
    }
    Medicamento[] inventarioOrdenado = mostrarInventario
            ? SigouamStore.medicamentosOrdenados(application, ordenInv, true)
            : new Medicamento[0];
%>

<main class="contenedor">
    <%-- Encabezado de la sección --%>
    <div class="titulo-seccion">
        <div>
            <small class="verde">● Servicio operativo</small>
            <h2>Módulo Farmacia</h2>
        </div>
        <span class="pill-info"><%= pendientes.length %> recetas pendientes</span>
    </div>

    <div class="columnas">
        <%-- Columna izquierda: cola de recetas pendientes --%>
        <section class="tarjeta col-izq">
            <div class="fila-space">
                <div>
                    <h3>Recetas pendientes</h3>
                    <small>Por orden de emisión</small>
                </div>
                <span class="circulo-azul"><%= pendientes.length %></span>
            </div>

            <div class="banner-paciente" style="margin: 15px 0;">
                <span class="tag baja">● SERVICIO OPERATIVO</span>
                <div style="text-align: right;">
                    <small style="font-size: 10px; color: #64748b;">ESTIMADO</small><br>
                    <strong><%= pendientes.length * 3 %> min</strong>
                </div>
            </div>

            <div class="lista-pacientes">
                <% if (pendientes.length == 0) { %>
                    <div class="dato-box">No hay recetas en cola. Finaliza una consulta con medicamentos.</div>
                <% } %>
                <%
                    for (int i = 0; i < pendientes.length; i++) {
                        Receta r = pendientes[i];
                %>
                    <div class="paciente <%= i == 0 ? "seleccionado" : "" %>">
                        <div class="avatar <%= i == 0 ? "azul" : "" %>"><%= String.format("%02d", i + 1) %></div>
                        <div class="info">
                            <strong><%= SigouamStore.escHtml(r.getFolio()) %></strong>
                            <% if (i == 0) { %>
                                <span style="color:#0b5394; font-size:11px; font-weight:bold;"> ● SIGUIENTE</span>
                            <% } %>
                            <br>
                            <span><%= SigouamStore.escHtml(r.getPacienteNombre()) %></span>
                            <p><%= SigouamStore.escHtml(r.getConsultorio()) %> · Emitida <%= r.getHoraEmisionTexto() %></p>
                        </div>
                        <div style="text-align: right;">
                            <strong style="<%= i == 0 ? "color:#dc2626;" : "" %>"><%= r.getMinutosEspera() %> min</strong><br>
                            <small style="font-size: 11px; color: #64748b;">de espera</small>
                        </div>
                    </div>
                <% } %>
            </div>

            <a href="index.jsp?vista=farmacia" class="btn-outline full" style="border-radius: 6px;text-decoration:none;display:block;text-align:center;margin-top:10px;padding:8px 14px;">↻ Actualizar</a>
        </section>

        <%-- Columna derecha: inventario o detalle de receta --%>
        <section class="tarjeta col-der">
            <% if (mostrarInventario) { %>
                <div class="fila-space">
                    <div>
                        <h3>Inventario de medicamentos</h3>
                        <small><%= bajas %> con existencia baja (≤ 50)</small>
                    </div>
                    <a href="index.jsp?vista=farmacia" class="btn-outline" style="border-radius: 6px;text-decoration:none;padding:8px 12px;">Volver a receta</a>
                </div>

                <form method="get" action="index.jsp" id="formOrdenFarmacia" style="margin: 10px 0;">
                    <input type="hidden" name="vista" value="farmacia">
                    <input type="hidden" name="inv" value="1">
                    <label>Ordenar inventario</label>
                    <select name="orden" id="selectOrdenFarmacia">
                        <option value="cantidad" <%= "cantidad".equals(ordenInv) ? "selected" : "" %>>Menor existencia primero</option>
                        <option value="caducidad" <%= "caducidad".equals(ordenInv) ? "selected" : "" %>>Próximo a caducar primero</option>
                        <option value="nombre" <%= "nombre".equals(ordenInv) ? "selected" : "" %>>Nombre (A-Z)</option>
                        <option value="id" <%= "id".equals(ordenInv) ? "selected" : "" %>>ID</option>
                    </select>
                </form>

                <div class="fila-tabla encabezado-tabla" style="margin-top: 15px">
                    <span style="width:40%;">MEDICAMENTO</span>
                    <span style="width:20%;">CATEGORÍA</span>
                    <span style="width:15%; text-align:center;">CANTIDAD</span>
                    <span style="width:15%;">CADUCIDAD</span>
                    <span style="width:10%; text-align:right;">ESTADO</span>
                </div>

                <div class="lista-pacientes">
                    <%
                        for (int i = 0; i < inventarioOrdenado.length; i++) {
                            Medicamento m = inventarioOrdenado[i];
                    %>
                        <div class="paciente fila-tabla <%= m.esExistenciaBaja() ? "fila-alerta" : "" %>">
                            <div style="width:40%;"><strong>#<%= m.getId() %> <%= SigouamStore.escHtml(m.getNombre()) %></strong></div>
                            <span style="width:20%;"><%= SigouamStore.escHtml(m.getCategoria()) %></span>
                            <strong style="width:15%; text-align:center;"><%= m.getCantidad() %></strong>
                            <span style="width:15%;"><%= SigouamStore.escHtml(m.getCaducidad()) %></span>
                            <div style="width:10%; text-align:right;">
                                <span class="tag <%= m.esExistenciaBaja() ? "media" : "baja" %>">● <%= m.esExistenciaBaja() ? "BAJA" : "OK" %></span>
                            </div>
                        </div>
                    <% } %>
                </div>

                <div style="margin-top:20px;">
                    <a href="index.jsp?vista=admin" class="btn-azul" style="border-radius: 6px;text-decoration:none;padding:10px 14px;">Gestionar catálogo en Administración</a>
                </div>
            <% } else if (actual == null) { %>
                <h3>Detalle de receta</h3>
                <div class="dato-box" style="margin-top:12px;">No hay receta para despachar.</div>
                <a href="index.jsp?vista=farmacia&inv=1" class="btn-outline" style="border-radius: 6px;text-decoration:none;padding:8px 12px;display:inline-block;margin-top:12px;">Ver inventario</a>
            <%
                } else {
                    Lista<AccionClinica> items = actual.getItems();
            %>
                <div class="fila-space">
                    <div>
                        <h3>Receta <%= SigouamStore.escHtml(actual.getFolio()) %></h3>
                        <small>Siguiente en preparación · Emitida <%= actual.getHoraEmisionTexto() %></small>
                    </div>
                    <div>
                        <a href="index.jsp?vista=farmacia&inv=1" class="btn-outline" style="border-radius: 6px;text-decoration:none;padding:8px 12px;">Ver inventario</a>
                    </div>
                </div>

                <div class="banner-paciente">
                    <div style="display: flex; align-items: center; gap: 12px;">
                        <div class="avatar azul grande"><%= SigouamStore.escHtml(actual.getIniciales()) %></div>
                        <div>
                            <strong><%= SigouamStore.escHtml(actual.getPacienteNombre()) %></strong><br>
                            <small><%= actual.getPacienteEdad() %> años · Paciente #<%= actual.getPacienteId() %></small>
                        </div>
                    </div>
                    <div style="text-align: right;">
                        <small style="font-size: 11px; color: #64748b;">ORIGEN</small><br>
                        <strong><%= SigouamStore.escHtml(actual.getConsultorio()) %></strong>
                    </div>
                </div>

                <div class="fila-tabla encabezado-tabla">
                    <span style="width: 35%;">MEDICAMENTO</span>
                    <span style="width: 15%; text-align: center;">DOSIS</span>
                    <span style="width: 18%; text-align: center;">FRECUENCIA</span>
                    <span style="width: 15%; text-align: center;">CANTIDAD</span>
                    <span style="width: 17%; text-align: right;">EXISTENCIA</span>
                </div>

                <div class="lista-pacientes">
                    <%
                        for (int i = 0; i < items.tamanio(); i++) {
                            AccionClinica item = items.obtener(i);
                            Medicamento stock = SigouamStore.buscarMedicamentoPorNombre(application, item.getDescripcion());
                            boolean baja = stock != null && stock.esExistenciaBaja();
                    %>
                    <div class="paciente fila-tabla <%= baja ? "fila-alerta" : "" %>">
                        <div style="width: 35%; display: flex; align-items: center; gap: 10px;">
                            <span class="num" <%= baja ? "style=\"background:#fef08a;color:#854d0e;\"" : "" %>><%= i + 1 %></span>
                            <div>
                                <strong><%= SigouamStore.escHtml(item.getDescripcion()) %></strong>
                                <p><%= SigouamStore.escHtml(item.getTipo()) %></p>
                            </div>
                        </div>
                        <span style="width: 15%; display: flex; align-items: center; justify-content: center;"><%= item.getDosis() != null ? SigouamStore.escHtml(item.getDosis()) : "—" %></span>
                        <span style="width: 18%; display: flex; align-items: center; justify-content: center;"><%= item.getFrecuencia() != null ? SigouamStore.escHtml(item.getFrecuencia()) : "—" %></span>
                        <strong style="width: 15%; display: flex; align-items: center; justify-content: center;"><%= item.getCantidad() %></strong>
                        <div style="width: 17%; display: flex; align-items: center; justify-content: center;">
                            <% if (stock == null) { %>
                            <span class="tag media">● N/D</span>
                            <% } else { %>
                            <span class="tag <%= baja ? "media" : "baja" %>"><%= stock.getCantidad() %></span>
                            <% } %>
                        </div>
                    </div>
                    <% } %>
                </div>

                <% if (bajas > 0) { %>
                    <div class="alerta-amarilla fila-space">
                        <span>⚠️ Hay <%= bajas %> medicamento(s) con existencia baja en inventario.</span>
                        <a href="index.jsp?vista=farmacia&inv=1" style="border-radius: 6px;color: #854d0e; font-weight: bold; text-decoration: none;">Ver inventario</a>
                    </div>
                <% } %>

                <div id="mensajeFarmacia" style="display:none; margin-top:12px; margin-bottom:0;"></div>

                <div class="fila-space" style="margin-top: 20px;">
                    <form method="post" action="farmacia" id="formDespacharReceta">
                        <input type="hidden" name="accion" value="despachar">
                        <button type="submit" class="btn-azul">Confirmar entrega</button>
                    </form>
                </div>
            <% } %>
        </section>
    </div>
</main>
