<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ page import="mx.edu.utez.int_nelida.SigouamStore" %>
<%@ page import="mx.edu.utez.int_nelida.Adicionales.*" %>
<%
    SigouamStore.inicializar(application);
    Lista<Medicamento> meds = SigouamStore.medicamentos(application);
    int total = meds.tamanio();
    int bajas = 0;
    for (int i = 0; i < total; i++) {
        if (meds.obtener(i).esExistenciaBaja()) bajas++;
    }

    String editId = request.getParameter("edit");
    Medicamento editando = null;
    if (editId != null) {
        try {
            editando = SigouamStore.buscarMedicamentoPorId(application, Integer.parseInt(editId));
        } catch (Exception ignored) {}
    }
%>

<main class="contenedor">

    <div class="titulo-seccion">
        <div>
            <small class="verde">● Servicio operativo <span style="color:#64748b; font-weight:normal;">· Catálogo de medicamentos</span></small>
            <h2>Administración</h2>
        </div>
        <span class="pill-info">CRUD de medicamentos · sin roles</span>
    </div>

    <div class="fila-space gap" style="margin-bottom: 20px;">
        <div class="tarjeta" style="flex: 1;">
            <div class="fila-space">
                <small style="color: #64748b;">Medicamentos</small>
                <span>💊</span>
            </div>
            <h2 style="margin: 6px 0;"><%= total %></h2>
            <small style="color: #94a3b8;"><%= bajas %> con existencia baja</small>
        </div>
        <div class="tarjeta" style="flex: 1;">
            <div class="fila-space">
                <small style="color: #64748b;">En espera (triage)</small>
                <span>🩺</span>
            </div>
            <h2 style="margin: 6px 0;"><%= SigouamStore.colaTriage(application).tamanio() %></h2>
            <small style="color: #94a3b8;">cola con prioridad</small>
        </div>
        <div class="tarjeta" style="flex: 1;">
            <div class="fila-space">
                <small style="color: #64748b;">Recetas pendientes</small>
                <span>📋</span>
            </div>
            <h2 style="margin: 6px 0;"><%= SigouamStore.colaFarmacia(application).tamanio() %></h2>
            <small style="color: #94a3b8;">cola FIFO farmacia</small>
        </div>
        <div class="tarjeta" style="flex: 1;">
            <div class="fila-space">
                <small style="color: #64748b;">Atendidos hoy</small>
                <span>✅</span>
            </div>
            <h2 style="margin: 6px 0;"><%= SigouamStore.atendidosDia(application) %></h2>
            <small style="color: #94a3b8;">consultas finalizadas</small>
        </div>
    </div>

    <div class="columnas">

        <section class="tarjeta col-der">
            <div class="sub-tabs">
                <button class="sub-tab activo" type="button">Medicamentos</button>
            </div>

            <div class="fila-tabla encabezado-tabla" style="margin-top:15px;">
                <span style="width: 8%;">ID</span>
                <span style="width: 28%;">NOMBRE</span>
                <span style="width: 18%;">CATEGORÍA</span>
                <span style="width: 14%; text-align:center;">CANTIDAD</span>
                <span style="width: 16%;">CADUCIDAD</span>
                <span style="width: 16%; text-align: right;">ACCIONES</span>
            </div>

            <div class="lista-pacientes">
                <% if (total == 0) { %>
                    <div class="dato-box">No hay medicamentos. Agrega el primero.</div>
                <% } %>
                <% for (int i = 0; i < total; i++) {
                    Medicamento m = meds.obtener(i);
                %>
                <div class="paciente fila-tabla <%= m.esExistenciaBaja() ? "fila-alerta" : "" %>">
                    <span style="width: 8%; color:#64748b;">#<%= m.getId() %></span>
                    <strong style="width: 28%;"><%= m.getNombre() %></strong>
                    <span style="width: 18%;"><%= m.getCategoria() %></span>
                    <strong style="width: 14%; text-align:center;"><%= m.getCantidad() %></strong>
                    <span style="width: 16%;"><%= m.getCaducidad() %></span>
                    <div style="width: 16%; text-align: right;">
                        <a class="btn-mini" href="index.jsp?vista=admin&edit=<%= m.getId() %>">✏️</a>
                        <form method="post" action="medicamento" style="display:inline;">
                            <input type="hidden" name="accion" value="eliminar">
                            <input type="hidden" name="id" value="<%= m.getId() %>">
                            <button type="submit" class="btn-mini rojo" onclick="return confirm('¿Eliminar medicamento?');">🗑</button>
                        </form>
                    </div>
                </div>
                <% } %>
            </div>

            <div class="fila-space" style="margin-top: 15px;">
                <small style="color: #64748b;">Catálogo en memoria (Lista enlazada) · Persistencia solo mientras el servidor esté activo</small>
                <a href="index.jsp?vista=farmacia&inv=1" class="btn-outline" style="text-decoration:none;padding:8px 12px;">Ver en Farmacia</a>
            </div>
        </section>

        <section class="tarjeta col-izq">
            <h3><%= editando != null ? "Editar medicamento #" + editando.getId() : "Nuevo medicamento" %></h3>
            <small>Registro del catálogo para farmacia</small>

            <form method="post" action="medicamento">
                <input type="hidden" name="accion" value="<%= editando != null ? "actualizar" : "crear" %>">
                <% if (editando != null) { %>
                    <input type="hidden" name="id" value="<%= editando.getId() %>">
                <% } %>

                <label><strong>Nombre</strong></label>
                <input type="text" name="nombre" required
                       value="<%= editando != null ? editando.getNombre() : "" %>"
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
                               value="<%= editando != null ? editando.getCategoria() : "" %>"
                               placeholder="Analgésico, etc.">
                    </div>
                </div>

                <label>Caducidad</label>
                <input type="text" name="caducidad"
                       value="<%= editando != null ? editando.getCaducidad() : "" %>"
                       placeholder="AAAA-MM-DD">

                <div class="dato-box" style="margin: 12px 0; font-size: 11px; color: #475569;">
                    Existencia ≤ 50 se marca como baja en Farmacia.
                </div>

                <div class="fila-botones">
                    <% if (editando != null) { %>
                        <a href="index.jsp?vista=admin" class="btn-outline" style="text-decoration:none;padding:10px 14px;">Cancelar</a>
                    <% } %>
                    <button type="submit" class="btn-azul">💾 <%= editando != null ? "Guardar cambios" : "Guardar medicamento" %></button>
                </div>
            </form>
        </section>
    </div>
</main>
