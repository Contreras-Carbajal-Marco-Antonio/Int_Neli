<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ page import="mx.edu.utez.int_nelida.SigouamStore" %>
<%@ page import="mx.edu.utez.int_nelida.Adicionales.*" %>
<%
    SigouamStore.inicializar(application);
    Cola<Receta> cola = SigouamStore.colaFarmacia(application);
    Receta[] pendientes = cola.aArreglo(new Receta[0]);
    Receta actual = cola.estaVacia() ? null : cola.consultarPrimero();
    Lista<Medicamento> inventario = SigouamStore.medicamentos(application);
    boolean mostrarInventario = "1".equals(request.getParameter("inv"));
    int bajas = 0;
    for (int i = 0; i < inventario.tamanio(); i++) {
        if (inventario.obtener(i).esExistenciaBaja()) bajas++;
    }
%>

<main class="contenedor">

    <div class="titulo-seccion">
        <div>
            <small class="verde">● Servicio operativo <span style="color:#64748b; font-weight:normal;">· Cola FIFO de recetas (E2)</span></small>
            <h2>Módulo Farmacia</h2>
        </div>
        <span class="pill-info"><%= pendientes.length %> recetas pendientes</span>
    </div>

    <div class="columnas">

        <section class="tarjeta col-izq">
            <div class="fila-space">
                <div>
                    <h3>Recetas pendientes</h3>
                    <small>En estricto orden de emisión</small>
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

            <div class="fila-space encabezado-tabla" style="padding: 0 5px;">
                <span>ORDEN &nbsp;&nbsp; RECETA Y PACIENTE</span>
                <span>ESPERA</span>
            </div>

            <div class="lista-pacientes">
                <% if (pendientes.length == 0) { %>
                    <div class="dato-box">No hay recetas en cola. Finaliza una consulta con medicamentos.</div>
                <% } %>
                <% for (int i = 0; i < pendientes.length; i++) {
                    Receta r = pendientes[i];
                %>
                <div class="paciente <%= i == 0 ? "seleccionado" : "" %>">
                    <div class="avatar <%= i == 0 ? "azul" : "" %>"><%= String.format("%02d", i + 1) %></div>
                    <div class="info">
                        <strong><%= r.getFolio() %></strong>
                        <% if (i == 0) { %><span style="color:#0b5394; font-size:11px; font-weight:bold;"> ● SIGUIENTE</span><% } %><br>
                        <span><%= r.getPacienteNombre() %></span>
                        <p><%= r.getConsultorio() %> · Emitida <%= r.getHoraEmisionTexto() %></p>
                    </div>
                    <div style="text-align: right;">
                        <strong style="<%= i == 0 ? "color:#dc2626;" : "" %>"><%= r.getMinutosEspera() %> min</strong><br>
                        <small style="font-size: 11px; color: #64748b;">de espera</small>
                    </div>
                </div>
                <% } %>
            </div>

            <a href="index.jsp?vista=farmacia" class="btn-outline full" style="text-decoration:none;display:block;text-align:center;margin-top:10px;">↻ Actualizar</a>
        </section>

        <section class="tarjeta col-der">
            <% if (mostrarInventario) { %>
                <div class="fila-space">
                    <div>
                        <h3>Inventario de medicamentos</h3>
                        <small><%= bajas %> con existencia baja (≤ 50)</small>
                    </div>
                    <a href="index.jsp?vista=farmacia" class="btn-outline" style="text-decoration:none;padding:8px 12px;">Volver a receta</a>
                </div>
                <div class="fila-tabla encabezado-tabla">
                    <span style="width:40%;">MEDICAMENTO</span>
                    <span style="width:20%;">CATEGORÍA</span>
                    <span style="width:15%; text-align:center;">CANTIDAD</span>
                    <span style="width:15%;">CADUCIDAD</span>
                    <span style="width:10%; text-align:right;">ESTADO</span>
                </div>
                <div class="lista-pacientes">
                    <% for (int i = 0; i < inventario.tamanio(); i++) {
                        Medicamento m = inventario.obtener(i);
                    %>
                    <div class="paciente fila-tabla <%= m.esExistenciaBaja() ? "fila-alerta" : "" %>">
                        <div style="width:40%;"><strong>#<%= m.getId() %> <%= m.getNombre() %></strong></div>
                        <span style="width:20%;"><%= m.getCategoria() %></span>
                        <strong style="width:15%; text-align:center;"><%= m.getCantidad() %></strong>
                        <span style="width:15%;"><%= m.getCaducidad() %></span>
                        <div style="width:10%; text-align:right;">
                            <span class="tag <%= m.esExistenciaBaja() ? "media" : "baja" %>">
                                ● <%= m.esExistenciaBaja() ? "BAJA" : "OK" %>
                            </span>
                        </div>
                    </div>
                    <% } %>
                </div>
                <div style="margin-top:12px;">
                    <a href="index.jsp?vista=admin" class="btn-azul" style="text-decoration:none;padding:10px 14px;">Gestionar catálogo en Administración</a>
                </div>
            <% } else if (actual == null) { %>
                <h3>Detalle de receta</h3>
                <div class="dato-box" style="margin-top:12px;">No hay receta para despachar.</div>
                <a href="index.jsp?vista=farmacia&inv=1" class="btn-outline" style="text-decoration:none;padding:8px 12px;display:inline-block;margin-top:12px;">Ver inventario</a>
            <% } else {
                Lista<AccionClinica> items = actual.getItems();
            %>
            <div class="fila-space">
                <div>
                    <h3>Receta <%= actual.getFolio() %></h3>
                    <small>Siguiente en preparación · Emitida <%= actual.getHoraEmisionTexto() %></small>
                </div>
                <div>
                    <a href="index.jsp?vista=farmacia&inv=1" class="btn-outline" style="text-decoration:none;padding:8px 12px;">Ver inventario</a>
                </div>
            </div>

            <div class="banner-paciente">
                <div style="display: flex; align-items: center; gap: 12px;">
                    <div class="avatar azul grande"><%= actual.getIniciales() %></div>
                    <div>
                        <strong><%= actual.getPacienteNombre() %></strong><br>
                        <small><%= actual.getPacienteEdad() %> años · Paciente #<%= actual.getPacienteId() %></small>
                    </div>
                </div>
                <div style="text-align: right;">
                    <small style="font-size: 11px; color: #64748b;">ORIGEN</small><br>
                    <strong><%= actual.getConsultorio() %></strong>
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
                <% for (int i = 0; i < items.tamanio(); i++) {
                    AccionClinica item = items.obtener(i);
                    Medicamento stock = SigouamStore.buscarMedicamentoPorNombre(application, item.getDescripcion());
                    boolean baja = stock != null && stock.esExistenciaBaja();
                %>
                <div class="paciente fila-tabla <%= baja ? "fila-alerta" : "" %>">
                    <div style="width: 35%; display: flex; align-items: center; gap: 10px;">
                        <span class="num" <%= baja ? "style=\"background:#fef08a;color:#854d0e;\"" : "" %>><%= i + 1 %></span>
                        <div>
                            <strong><%= item.getDescripcion() %></strong>
                            <p><%= item.getTipo() %></p>
                        </div>
                    </div>
                    <span style="width: 15%; text-align: center;"><%= item.getDosis() != null ? item.getDosis() : "—" %></span>
                    <span style="width: 18%; text-align: center;"><%= item.getFrecuencia() != null ? item.getFrecuencia() : "—" %></span>
                    <strong style="width: 15%; text-align: center;"><%= item.getCantidad() %></strong>
                    <div style="width: 17%; text-align: right;">
                        <% if (stock == null) { %>
                            <span class="tag media">● N/D</span>
                        <% } else { %>
                            <span class="tag <%= baja ? "media" : "baja" %>">● <%= baja ? "BAJA" : "OK" %> (<%= stock.getCantidad() %>)</span>
                        <% } %>
                    </div>
                </div>
                <% } %>
            </div>

            <% if (bajas > 0) { %>
            <div class="alerta-amarilla fila-space">
                <span>⚠️ Hay <%= bajas %> medicamento(s) con existencia baja en inventario.</span>
                <a href="index.jsp?vista=farmacia&inv=1" style="color: #854d0e; font-weight: bold; text-decoration: none;">Ver inventario</a>
            </div>
            <% } %>

            <div class="fila-space" style="margin-top: 20px;">
                <small style="color: #64748b;">dequeue() despacha la receta más antigua.</small>
                <form method="post" action="farmacia">
                    <input type="hidden" name="accion" value="despachar">
                    <button type="submit" class="btn-azul">✓ Confirmar entrega</button>
                </form>
            </div>
            <% } %>
        </section>
    </div>
</main>
