<%@ page contentType="text/html;charset=UTF-8" language="java" %><%-- Página HTML en UTF-8 escrita con Java --%>
<%@ page import="mx.edu.utez.int_nelida.SigouamStore" %><%-- Importa el almacén de datos en memoria --%>
<%@ page import="mx.edu.utez.int_nelida.Adicionales.*" %><%-- Importa modelos y estructuras propias --%>
<%-- Preparación de datos de farmacia --%>
<% // Bloque Java que prepara los datos
    SigouamStore.inicializar(application); // Asegura que las estructuras existan
    Cola<Receta> cola = SigouamStore.colaFarmacia(application); // Cola de recetas
    Receta[] pendientes = cola.aArreglo(new Receta[0]); // Recetas en orden de llegada
    Receta actual = cola.estaVacia() ? null : cola.consultarPrimero(); // Receta al frente (o null)
    Lista<Medicamento> inventario = SigouamStore.medicamentos(application); // Catálogo de medicamentos
    boolean mostrarInventario = "1".equals(request.getParameter("inv")); // true si la URL trae ?inv=1
    int bajas = 0; // Contador de existencias bajas
    for (int i = 0; i < inventario.tamanio(); i++) { // Recorre el inventario
        if (inventario.obtener(i).esExistenciaBaja()) { // Si tiene existencia baja
            bajas++; // La cuenta
        }
    }

    String ordenInv = request.getParameter("orden"); // Orden elegido para el inventario
    if (ordenInv == null || ordenInv.isEmpty()) { // Si no viene
        ordenInv = "cantidad"; // Por defecto ordena por cantidad
    }
    Medicamento[] inventarioOrdenado = mostrarInventario // Si se muestra el inventario
            ? SigouamStore.medicamentosOrdenados(application, ordenInv, true) // lo ordena con MergeSort
            : new Medicamento[0]; // si no, arreglo vacío
%><%-- Fin del bloque Java --%>

<main class="contenedor"><%-- Contenedor principal de la vista --%>
    <%-- Encabezado de la sección --%>
    <div class="titulo-seccion"><%-- Encabezado de la sección --%>
        <div><%-- Bloque de títulos --%>
            <small class="verde">● Servicio operativo</small><%-- Estado del servicio --%>
            <h2>Módulo Farmacia</h2><%-- Título de la vista --%>
        </div><%-- Fin del bloque de títulos --%>
        <span class="pill-info"><%= pendientes.length %> recetas pendientes</span><%-- Total de recetas pendientes --%>
    </div><%-- Fin del encabezado --%>

    <div class="columnas"><%-- Contenedor de dos columnas --%>
        <%-- Columna izquierda: cola de recetas pendientes --%>
        <section class="tarjeta col-izq"><%-- Columna izquierda --%>
            <div class="fila-space"><%-- Fila del título --%>
                <div><%-- Bloque de títulos --%>
                    <h3>Recetas pendientes</h3><%-- Título de la tarjeta --%>
                    <small>Por orden de emisión</small><%-- Descripción --%>
                </div><%-- Fin del bloque de títulos --%>
                <span class="circulo-azul"><%= pendientes.length %></span><%-- Total en círculo azul --%>
            </div><%-- Fin de la fila --%>

            <div class="banner-paciente" style="margin: 15px 0;"><%-- Banner de estado --%>
                <span class="tag baja">● SERVICIO OPERATIVO</span><%-- Etiqueta de servicio operativo --%>
                <div style="text-align: right;"><%-- Bloque del tiempo estimado --%>
                    <small style="font-size: 10px; color: #64748b;">ESTIMADO</small><br><%-- Etiqueta --%>
                    <strong><%= pendientes.length * 3 %> min</strong><%-- 3 minutos por receta --%>
                </div><%-- Fin del bloque --%>
            </div><%-- Fin del banner --%>

            <div class="lista-pacientes"><%-- Lista de recetas --%>
                <% if (pendientes.length == 0) { %><%-- Si no hay recetas --%>
                    <div class="dato-box">No hay recetas en cola. Finaliza una consulta con medicamentos.</div><%-- Aviso de cola vacía --%>
                <% } %><%-- Fin del if --%>
                <% // Bloque Java
                    for (int i = 0; i < pendientes.length; i++) { // Recorre las recetas
                        Receta r = pendientes[i]; // Receta actual
                %><%-- Fin del bloque Java --%>
                    <div class="paciente <%= i == 0 ? "seleccionado" : "" %>"><%-- Fila de la receta (resalta la primera) --%>
                        <div class="avatar <%= i == 0 ? "azul" : "" %>"><%= String.format("%02d", i + 1) %></div><%-- Número de posición --%>
                        <div class="info"><%-- Bloque de datos --%>
                            <strong><%= SigouamStore.escHtml(r.getFolio()) %></strong><%-- Folio de la receta --%>
                            <% if (i == 0) { %><%-- Si es la primera --%>
                                <span style="color:#0b5394; font-size:11px; font-weight:bold;"> ● SIGUIENTE</span><%-- Etiqueta de siguiente --%>
                            <% } %><%-- Fin del if --%>
                            <br><%-- Salto de línea --%>
                            <span><%= SigouamStore.escHtml(r.getPacienteNombre()) %></span><%-- Nombre del paciente --%>
                            <p><%= SigouamStore.escHtml(r.getConsultorio()) %> · Emitida <%= r.getHoraEmisionTexto() %></p><%-- Consultorio y hora de emisión --%>
                        </div><%-- Fin del bloque de datos --%>
                        <div style="text-align: right;"><%-- Bloque del tiempo de espera --%>
                            <strong style="<%= i == 0 ? "color:#dc2626;" : "" %>"><%= r.getMinutosEspera() %> min</strong><br><%-- Minutos de espera (rojo si es la primera) --%>
                            <small style="font-size: 11px; color: #64748b;">de espera</small><%-- Etiqueta --%>
                        </div><%-- Fin del bloque --%>
                    </div><%-- Fin de la fila --%>
                <% } %><%-- Fin del for --%>
            </div><%-- Fin de la lista --%>

            <a href="index.jsp?vista=farmacia" class="btn-outline full" style="border-radius: 6px;text-decoration:none;display:block;text-align:center;margin-top:10px;padding:8px 14px;">↻ Actualizar</a><%-- Botón para actualizar la vista --%>
        </section><%-- Fin de la columna izquierda --%>

        <%-- Columna derecha: inventario o detalle de receta --%>
        <section class="tarjeta col-der"><%-- Columna derecha --%>
            <% if (mostrarInventario) { %><%-- Si se pidió ver el inventario --%>
                <div class="fila-space"><%-- Fila del título --%>
                    <div><%-- Bloque de títulos --%>
                        <h3>Inventario de medicamentos</h3><%-- Título de la tarjeta --%>
                        <small><%= bajas %> con existencia baja (≤ 50)</small><%-- Medicamentos con existencia baja --%>
                    </div><%-- Fin del bloque de títulos --%>
                    <a href="index.jsp?vista=farmacia" class="btn-outline" style="border-radius: 6px;text-decoration:none;padding:8px 12px;">Volver a receta</a><%-- Botón para volver a la receta --%>
                </div><%-- Fin de la fila --%>

                <form method="get" action="index.jsp" id="formOrdenFarmacia" style="margin: 10px 0;"><%-- Formulario para ordenar el inventario --%>
                    <input type="hidden" name="vista" value="farmacia"><%-- Mantiene la vista de farmacia --%>
                    <input type="hidden" name="inv" value="1"><%-- Mantiene el inventario abierto --%>
                    <label>Ordenar inventario</label><%-- Etiqueta del orden --%>
                    <select name="orden" id="selectOrdenFarmacia"><%-- Lista de opciones de orden --%>
                        <option value="cantidad" <%= "cantidad".equals(ordenInv) ? "selected" : "" %>>Menor existencia primero</option><%-- Menor existencia primero --%>
                        <option value="caducidad" <%= "caducidad".equals(ordenInv) ? "selected" : "" %>>Próximo a caducar primero</option><%-- Próximo a caducar primero --%>
                        <option value="nombre" <%= "nombre".equals(ordenInv) ? "selected" : "" %>>Nombre (A-Z)</option><%-- Por nombre --%>
                        <option value="id" <%= "id".equals(ordenInv) ? "selected" : "" %>>ID</option><%-- Por id --%>
                    </select><%-- Fin de la lista --%>
                </form><%-- Fin del formulario --%>

                <div class="fila-tabla encabezado-tabla" style="margin-top: 15px"><%-- Encabezado de la tabla --%>
                    <span style="width:40%;">MEDICAMENTO</span><%-- Columna de medicamento --%>
                    <span style="width:20%;">CATEGORÍA</span><%-- Columna de categoría --%>
                    <span style="width:15%; text-align:center;">CANTIDAD</span><%-- Columna de cantidad --%>
                    <span style="width:15%;">CADUCIDAD</span><%-- Columna de caducidad --%>
                    <span style="width:10%; text-align:right;">ESTADO</span><%-- Columna de estado --%>
                </div><%-- Fin del encabezado --%>

                <div class="lista-pacientes"><%-- Lista del inventario --%>
                    <% // Bloque Java
                        for (int i = 0; i < inventarioOrdenado.length; i++) { // Recorre el inventario ordenado
                            Medicamento m = inventarioOrdenado[i]; // Medicamento actual
                    %><%-- Fin del bloque Java --%>
                        <div class="paciente fila-tabla <%= m.esExistenciaBaja() ? "fila-alerta" : "" %>"><%-- Fila (resaltada si tiene existencia baja) --%>
                            <div style="width:40%;"><strong>#<%= m.getId() %> <%= SigouamStore.escHtml(m.getNombre()) %></strong></div><%-- Id y nombre --%>
                            <span style="width:20%;"><%= SigouamStore.escHtml(m.getCategoria()) %></span><%-- Categoría --%>
                            <strong style="width:15%; text-align:center;"><%= m.getCantidad() %></strong><%-- Cantidad --%>
                            <span style="width:15%;"><%= SigouamStore.escHtml(m.getCaducidad()) %></span><%-- Caducidad --%>
                            <div style="width:10%; text-align:right;"><%-- Columna de estado --%>
                                <span class="tag <%= m.esExistenciaBaja() ? "media" : "baja" %>">● <%= m.esExistenciaBaja() ? "BAJA" : "OK" %></span><%-- Etiqueta de bajo u OK --%>
                            </div><%-- Fin de la columna --%>
                        </div><%-- Fin de la fila --%>
                    <% } %><%-- Fin del for --%>
                </div><%-- Fin de la lista --%>

                <div style="margin-top:20px;"><%-- Bloque del botón --%>
                    <a href="index.jsp?vista=admin" class="btn-azul" style="border-radius: 6px;text-decoration:none;padding:10px 14px;">Gestionar catálogo en Administración</a><%-- Enlace a administración --%>
                </div><%-- Fin del bloque --%>
            <% } else if (actual == null) { %><%-- Si no hay receta para despachar --%>
                <h3>Detalle de receta</h3><%-- Título de la tarjeta --%>
                <div class="dato-box" style="margin-top:12px;">No hay receta para despachar.</div><%-- Aviso de que no hay receta --%>
                <a href="index.jsp?vista=farmacia&inv=1" class="btn-outline" style="border-radius: 6px;text-decoration:none;padding:8px 12px;display:inline-block;margin-top:12px;">Ver inventario</a><%-- Enlace al inventario --%>
            <% // Bloque Java
                } else { // Si hay receta
                    Lista<AccionClinica> items = actual.getItems(); // Medicamentos de la receta
            %><%-- Fin del bloque Java --%>
                <div class="fila-space"><%-- Fila del título --%>
                    <div><%-- Bloque de títulos --%>
                        <h3>Receta <%= SigouamStore.escHtml(actual.getFolio()) %></h3><%-- Folio de la receta --%>
                        <small>Siguiente en preparación · Emitida <%= actual.getHoraEmisionTexto() %></small><%-- Hora de emisión --%>
                    </div><%-- Fin del bloque de títulos --%>
                    <div><%-- Bloque del botón --%>
                        <a href="index.jsp?vista=farmacia&inv=1" class="btn-outline" style="border-radius: 6px;text-decoration:none;padding:8px 12px;">Ver inventario</a><%-- Enlace al inventario --%>
                    </div><%-- Fin del bloque --%>
                </div><%-- Fin de la fila --%>

                <div class="banner-paciente"><%-- Banner del paciente --%>
                    <div style="display: flex; align-items: center; gap: 12px;"><%-- Bloque de datos del paciente --%>
                        <div class="avatar azul grande"><%= SigouamStore.escHtml(actual.getIniciales()) %></div><%-- Iniciales --%>
                        <div><%-- Bloque de texto --%>
                            <strong><%= SigouamStore.escHtml(actual.getPacienteNombre()) %></strong><br><%-- Nombre del paciente --%>
                            <small><%= actual.getPacienteEdad() %> años · Paciente #<%= actual.getPacienteId() %></small><%-- Edad e id --%>
                        </div><%-- Fin del bloque de texto --%>
                    </div><%-- Fin del bloque de datos --%>
                    <div style="text-align: right;"><%-- Bloque del origen --%>
                        <small style="font-size: 11px; color: #64748b;">ORIGEN</small><br><%-- Etiqueta --%>
                        <strong><%= SigouamStore.escHtml(actual.getConsultorio()) %></strong><%-- Consultorio que emitió la receta --%>
                    </div><%-- Fin del bloque --%>
                </div><%-- Fin del banner --%>

                <div class="fila-tabla encabezado-tabla"><%-- Encabezado de la tabla --%>
                    <span style="width: 35%;">MEDICAMENTO</span><%-- Columna de medicamento --%>
                    <span style="width: 15%; text-align: center;">DOSIS</span><%-- Columna de dosis --%>
                    <span style="width: 18%; text-align: center;">FRECUENCIA</span><%-- Columna de frecuencia --%>
                    <span style="width: 15%; text-align: center;">CANTIDAD</span><%-- Columna de cantidad --%>
                    <span style="width: 17%; text-align: right;">EXISTENCIA</span><%-- Columna de existencia --%>
                </div><%-- Fin del encabezado --%>

                <div class="lista-pacientes"><%-- Lista de medicamentos de la receta --%>
                    <% // Bloque Java
                        for (int i = 0; i < items.tamanio(); i++) { // Recorre los medicamentos
                            AccionClinica item = items.obtener(i); // Medicamento recetado
                            Medicamento stock = SigouamStore.buscarMedicamentoPorNombre(application, item.getDescripcion()); // Lo busca en el inventario
                            boolean baja = stock != null && stock.esExistenciaBaja(); // true si tiene existencia baja
                    %><%-- Fin del bloque Java --%>
                    <div class="paciente fila-tabla <%= baja ? "fila-alerta" : "" %>"><%-- Fila (resaltada si tiene existencia baja) --%>
                        <div style="width: 35%; display: flex; align-items: center; gap: 10px;"><%-- Columna del medicamento --%>
                            <span class="num" <%= baja ? "style=\"background:#fef08a;color:#854d0e;\"" : "" %>><%= i + 1 %></span><%-- Número (amarillo si tiene existencia baja) --%>
                            <div><%-- Bloque de texto --%>
                                <strong><%= SigouamStore.escHtml(item.getDescripcion()) %></strong><%-- Nombre del medicamento --%>
                                <p><%= SigouamStore.escHtml(item.getTipo()) %></p><%-- Tipo de indicación --%>
                            </div><%-- Fin del bloque de texto --%>
                        </div><%-- Fin de la columna --%>
                        <span style="width: 15%; display: flex; align-items: center; justify-content: center;"><%= item.getDosis() != null ? SigouamStore.escHtml(item.getDosis()) : "—" %></span><%-- Dosis --%>
                        <span style="width: 18%; display: flex; align-items: center; justify-content: center;"><%= item.getFrecuencia() != null ? SigouamStore.escHtml(item.getFrecuencia()) : "—" %></span><%-- Frecuencia --%>
                        <strong style="width: 15%; display: flex; align-items: center; justify-content: center;"><%= item.getCantidad() %></strong><%-- Cantidad --%>
                        <div style="width: 17%; display: flex; align-items: center; justify-content: center;"><%-- Columna de existencia --%>
                            <% if (stock == null) { %><%-- Si no está en el inventario --%>
                            <span class="tag media">● N/D</span><%-- Etiqueta N/D --%>
                            <% } else { %><%-- Si sí está --%>
                            <span class="tag <%= baja ? "media" : "baja" %>"><%= stock.getCantidad() %></span><%-- Existencias actuales --%>
                            <% } %><%-- Fin del if --%>
                        </div><%-- Fin de la columna --%>
                    </div><%-- Fin de la fila --%>
                    <% } %><%-- Fin del for --%>
                </div><%-- Fin de la lista --%>

                <% if (bajas > 0) { %><%-- Si hay medicamentos con existencia baja --%>
                    <div class="alerta-amarilla fila-space"><%-- Alerta amarilla --%>
                        <span>⚠️ Hay <%= bajas %> medicamento(s) con existencia baja en inventario.</span><%-- Texto de la alerta --%>
                        <a href="index.jsp?vista=farmacia&inv=1" style="border-radius: 6px;color: #854d0e; font-weight: bold; text-decoration: none;">Ver inventario</a><%-- Enlace al inventario --%>
                    </div><%-- Fin de la alerta --%>
                <% } %><%-- Fin del if --%>

                <div id="mensajeFarmacia" style="display:none; margin-top:12px; margin-bottom:0;"></div><%-- Espacio para mensajes del JavaScript --%>

                <div class="fila-space" style="margin-top: 20px;"><%-- Fila del botón --%>
                    <form method="post" action="farmacia" id="formDespacharReceta"><%-- Formulario para despachar --%>
                        <input type="hidden" name="accion" value="despachar"><%-- Acción despachar --%>
                        <button type="submit" class="btn-azul">Confirmar entrega</button><%-- Botón para confirmar la entrega --%>
                    </form><%-- Fin del formulario --%>
                </div><%-- Fin de la fila --%>
            <% } %><%-- Fin del if --%>
        </section><%-- Fin de la columna derecha --%>
    </div><%-- Fin de las columnas --%>
</main><%-- Fin del contenedor principal --%>
