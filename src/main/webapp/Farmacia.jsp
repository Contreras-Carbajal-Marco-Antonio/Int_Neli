<%@ page contentType="text/html;charset=UTF-8" language="java" %><%-- Página HTML en UTF-8 escrita con Java --%>
<%@ page import="mx.edu.utez.int_nelida.SigouamStore" %><%-- Importa el almacén de datos en memoria --%>
<%@ page import="mx.edu.utez.int_nelida.Adicionales.*" %><%-- Importa modelos y estructuras propias --%>
<% // Bloque Java que prepara los datos de la página
    SigouamStore.inicializar(application); // Asegura que las estructuras existan
    Cola<Receta> cola = SigouamStore.colaFarmacia(application); // Obtiene la cola de recetas
    Receta[] pendientes = cola.aArreglo(new Receta[0]); // Recetas en orden de llegada
    Receta actual = cola.estaVacia() ? null : cola.consultarPrimero(); // Receta al frente (o null)
    Lista<Medicamento> inventario = SigouamStore.medicamentos(application); // Catálogo de medicamentos
    boolean mostrarInventario = "1".equals(request.getParameter("inv")); // true si la URL trae ?inv=1
    int bajas = 0; // Contador de medicamentos con existencia baja
    for (int i = 0; i < inventario.tamanio(); i++) { // Recorre el inventario
        if (inventario.obtener(i).esExistenciaBaja()) bajas++; // Cuenta los que tienen existencia baja
    }

    // Inventario ordenado con MergeSort (por defecto: menor existencia primero)
    String ordenInv = request.getParameter("orden"); // Campo de orden elegido
    if (ordenInv == null || ordenInv.isEmpty()) ordenInv = "cantidad"; // Por defecto ordena por cantidad
    Medicamento[] inventarioOrdenado = mostrarInventario // Si se muestra el inventario
            ? SigouamStore.medicamentosOrdenados(application, ordenInv, true) // lo ordena con MergeSort
            : new Medicamento[0]; // si no, arreglo vacío
%><%-- Fin del bloque Java --%>

<main class="contenedor"><%-- Contenedor principal de la vista --%>

    <div class="titulo-seccion"><%-- Encabezado de la sección --%>
        <div><%-- Bloque de títulos --%>
            <small class="verde">● Servicio operativo</small><%-- Estado del servicio --%>
            <h2>Módulo Farmacia</h2><%-- Título de la vista --%>
        </div><%-- Fin del bloque de títulos --%>
        <span class="pill-info"><%= pendientes.length %> recetas pendientes</span><%-- Total de recetas --%>
    </div><%-- Fin del encabezado --%>

    <div class="columnas"><%-- Contenedor de dos columnas --%>

        <section class="tarjeta col-izq"><%-- Columna izquierda: cola de recetas --%>
            <div class="fila-space"><%-- Fila del título --%>
                <div><%-- Bloque de títulos --%>
                    <h3>Recetas pendientes</h3><%-- Título de la tarjeta --%>
                    <small>En estricto orden de emisión</small><%-- Descripción --%>
                </div><%-- Fin del bloque de títulos --%>
                <span class="circulo-azul"><%= pendientes.length %></span><%-- Contador --%>
            </div><%-- Fin de la fila del título --%>

            <div class="banner-paciente" style="margin: 15px 0;"><%-- Banner de estado --%>
                <span class="tag baja">● SERVICIO OPERATIVO</span><%-- Indicador verde --%>
                <div style="text-align: right;"><%-- Bloque del estimado --%>
                    <small style="font-size: 10px; color: #64748b;">ESTIMADO</small><br><%-- Etiqueta --%>
                    <strong><%= pendientes.length * 3 %> min</strong><%-- Tiempo estimado: 3 min por receta --%>
                </div><%-- Fin del bloque --%>
            </div><%-- Fin del banner --%>

            <div class="fila-space encabezado-tabla" style="padding: 0 5px;"><%-- Encabezados de la lista --%>
                <span>ORDEN &nbsp;&nbsp; RECETA Y PACIENTE</span><%-- Columna izquierda --%>
                <span>ESPERA</span><%-- Columna derecha --%>
            </div><%-- Fin de encabezados --%>

            <div class="lista-pacientes"><%-- Lista de recetas --%>
                <% if (pendientes.length == 0) { %><%-- Si no hay recetas --%>
                    <div class="dato-box">No hay recetas en cola. Finaliza una consulta con medicamentos.</div><%-- Mensaje de vacío --%>
                <% } %><%-- Fin del if --%>
                <% for (int i = 0; i < pendientes.length; i++) { // Recorre cada receta pendiente
                    Receta r = pendientes[i]; // Receta actual
                %><%-- Fin del bloque Java --%>
                <div class="paciente <%= i == 0 ? "seleccionado" : "" %>"><%-- Fila; la primera se resalta --%>
                    <div class="avatar <%= i == 0 ? "azul" : "" %>"><%= String.format("%02d", i + 1) %></div><%-- Posición en la cola (01, 02...) --%>
                    <div class="info"><%-- Bloque de información --%>
                        <strong><%= r.getFolio() %></strong><%-- Folio de la receta --%>
                        <% if (i == 0) { %><span style="color:#0b5394; font-size:11px; font-weight:bold;"> ● SIGUIENTE</span><% } %><br><%-- Marca "SIGUIENTE" en la primera --%>
                        <span><%= r.getPacienteNombre() %></span><%-- Nombre del paciente --%>
                        <p><%= r.getConsultorio() %> · Emitida <%= r.getHoraEmisionTexto() %></p><%-- Consultorio y hora de emisión --%>
                    </div><%-- Fin del bloque de información --%>
                    <div style="text-align: right;"><%-- Bloque de espera --%>
                        <strong style="<%= i == 0 ? "color:#dc2626;" : "" %>"><%= r.getMinutosEspera() %> min</strong><br><%-- Minutos de espera (rojo si es la primera) --%>
                        <small style="font-size: 11px; color: #64748b;">de espera</small><%-- Texto auxiliar --%>
                    </div><%-- Fin del bloque de espera --%>
                </div><%-- Fin de la fila --%>
                <% } %><%-- Fin del for --%>
            </div><%-- Fin de la lista --%>

            <a href="index.jsp?vista=farmacia" class="btn-outline full" style="text-decoration:none;display:block;text-align:center;margin-top:10px;padding:8px 14px;">↻ Actualizar</a><%-- Recarga la vista (padding porque un <a> no hereda el relleno de los botones) --%>
        </section><%-- Fin de la columna izquierda --%>

        <section class="tarjeta col-der"><%-- Columna derecha: inventario o detalle de receta --%>
            <% if (mostrarInventario) { %><%-- Caso 1: mostrar inventario --%>
                <div class="fila-space"><%-- Fila del título --%>
                    <div><%-- Bloque de títulos --%>
                        <h3>Inventario de medicamentos</h3><%-- Título --%>
                        <small><%= bajas %> con existencia baja (≤ 50)</small><%-- Cuántos tienen existencia baja --%>
                    </div><%-- Fin del bloque de títulos --%>
                    <a href="index.jsp?vista=farmacia" class="btn-outline" style="text-decoration:none;padding:8px 12px;">Volver a receta</a><%-- Regresa al detalle de receta --%>
                </div><%-- Fin de la fila del título --%>
                <form method="get" action="index.jsp" style="margin: 10px 0;"><%-- Formulario para elegir el orden --%>
                    <input type="hidden" name="vista" value="farmacia"><%-- Mantiene la vista farmacia --%>
                    <input type="hidden" name="inv" value="1"><%-- Mantiene el inventario visible --%>
                    <label>Ordenar inventario (Merge Sort)</label><%-- Etiqueta --%>
                    <select name="orden" onchange="this.form.submit()"><%-- Al cambiar la opción se envía el formulario --%>
                        <option value="cantidad" <%= "cantidad".equals(ordenInv) ? "selected" : "" %>>Menor existencia primero</option><%-- Ordenar por cantidad --%>
                        <option value="caducidad" <%= "caducidad".equals(ordenInv) ? "selected" : "" %>>Próximo a caducar primero</option><%-- Ordenar por caducidad --%>
                        <option value="nombre" <%= "nombre".equals(ordenInv) ? "selected" : "" %>>Nombre (A-Z)</option><%-- Ordenar por nombre --%>
                        <option value="id" <%= "id".equals(ordenInv) ? "selected" : "" %>>ID</option><%-- Ordenar por id --%>
                    </select><%-- Fin de la lista --%>
                </form><%-- Fin del formulario --%>
                <div class="fila-tabla encabezado-tabla"><%-- Encabezados de la tabla --%>
                    <span style="width:40%;">MEDICAMENTO</span><%-- Columna nombre --%>
                    <span style="width:20%;">CATEGORÍA</span><%-- Columna categoría --%>
                    <span style="width:15%; text-align:center;">CANTIDAD</span><%-- Columna cantidad --%>
                    <span style="width:15%;">CADUCIDAD</span><%-- Columna caducidad --%>
                    <span style="width:10%; text-align:right;">ESTADO</span><%-- Columna estado --%>
                </div><%-- Fin de encabezados --%>
                <div class="lista-pacientes"><%-- Lista de medicamentos --%>
                    <% for (int i = 0; i < inventarioOrdenado.length; i++) { // Recorre el inventario ordenado
                        Medicamento m = inventarioOrdenado[i]; // Medicamento actual
                    %><%-- Fin del bloque Java --%>
                    <div class="paciente fila-tabla <%= m.esExistenciaBaja() ? "fila-alerta" : "" %>"><%-- Fila; amarilla si hay poca existencia --%>
                        <div style="width:40%;"><strong>#<%= m.getId() %> <%= m.getNombre() %></strong></div><%-- Id y nombre --%>
                        <span style="width:20%;"><%= m.getCategoria() %></span><%-- Categoría --%>
                        <strong style="width:15%; text-align:center;"><%= m.getCantidad() %></strong><%-- Cantidad --%>
                        <span style="width:15%;"><%= m.getCaducidad() %></span><%-- Caducidad --%>
                        <div style="width:10%; text-align:right;"><%-- Celda de estado --%>
                            <span class="tag <%= m.esExistenciaBaja() ? "media" : "baja" %>"><%-- Etiqueta amarilla o verde --%>
                                ● <%= m.esExistenciaBaja() ? "BAJA" : "OK" %><%-- Texto BAJA u OK --%>
                            </span><%-- Fin de la etiqueta --%>
                        </div><%-- Fin de la celda --%>
                    </div><%-- Fin de la fila --%>
                    <% } %><%-- Fin del for --%>
                </div><%-- Fin de la lista --%>
                <div style="margin-top:12px;"><%-- Bloque del enlace --%>
                    <a href="index.jsp?vista=admin" class="btn-azul" style="text-decoration:none;padding:10px 14px;">Gestionar catálogo en Administración</a><%-- Enlace a Administración --%>
                </div><%-- Fin del bloque --%>
            <% } else if (actual == null) { %><%-- Caso 2: no hay recetas --%>
                <h3>Detalle de receta</h3><%-- Título --%>
                <div class="dato-box" style="margin-top:12px;">No hay receta para despachar.</div><%-- Mensaje de vacío --%>
                <a href="index.jsp?vista=farmacia&inv=1" class="btn-outline" style="text-decoration:none;padding:8px 12px;display:inline-block;margin-top:12px;">Ver inventario</a><%-- Enlace al inventario --%>
            <% } else { // Caso 3: mostrar la receta al frente de la cola
                Lista<AccionClinica> items = actual.getItems(); // Medicamentos de la receta
            %><%-- Fin del bloque Java --%>
            <div class="fila-space"><%-- Fila del título --%>
                <div><%-- Bloque de títulos --%>
                    <h3>Receta <%= actual.getFolio() %></h3><%-- Folio de la receta --%>
                    <small>Siguiente en preparación · Emitida <%= actual.getHoraEmisionTexto() %></small><%-- Hora de emisión --%>
                </div><%-- Fin del bloque de títulos --%>
                <div><%-- Bloque del enlace --%>
                    <a href="index.jsp?vista=farmacia&inv=1" class="btn-outline" style="text-decoration:none;padding:8px 12px;">Ver inventario</a><%-- Enlace al inventario --%>
                </div><%-- Fin del bloque --%>
            </div><%-- Fin de la fila del título --%>

            <div class="banner-paciente"><%-- Banner con datos del paciente --%>
                <div style="display: flex; align-items: center; gap: 12px;"><%-- Bloque de avatar y nombre --%>
                    <div class="avatar azul grande"><%= actual.getIniciales() %></div><%-- Iniciales --%>
                    <div><%-- Bloque de texto --%>
                        <strong><%= actual.getPacienteNombre() %></strong><br><%-- Nombre del paciente --%>
                        <small><%= actual.getPacienteEdad() %> años · Paciente #<%= actual.getPacienteId() %></small><%-- Edad e id --%>
                    </div><%-- Fin del bloque de texto --%>
                </div><%-- Fin del bloque --%>
                <div style="text-align: right;"><%-- Bloque del origen --%>
                    <small style="font-size: 11px; color: #64748b;">ORIGEN</small><br><%-- Etiqueta --%>
                    <strong><%= actual.getConsultorio() %></strong><%-- Consultorio que emitió --%>
                </div><%-- Fin del bloque --%>
            </div><%-- Fin del banner --%>

            <div class="fila-tabla encabezado-tabla"><%-- Encabezados de la tabla --%>
                <span style="width: 35%;">MEDICAMENTO</span><%-- Columna medicamento --%>
                <span style="width: 15%; text-align: center;">DOSIS</span><%-- Columna dosis --%>
                <span style="width: 18%; text-align: center;">FRECUENCIA</span><%-- Columna frecuencia --%>
                <span style="width: 15%; text-align: center;">CANTIDAD</span><%-- Columna cantidad --%>
                <span style="width: 17%; text-align: right;">EXISTENCIA</span><%-- Columna existencia --%>
            </div><%-- Fin de encabezados --%>

            <div class="lista-pacientes"><%-- Lista de medicamentos recetados --%>
                <% for (int i = 0; i < items.tamanio(); i++) { // Recorre cada medicamento de la receta
                    AccionClinica item = items.obtener(i); // Medicamento recetado actual
                    Medicamento stock = SigouamStore.buscarMedicamentoPorNombre(application, item.getDescripcion()); // Lo busca en el inventario
                    boolean baja = stock != null && stock.esExistenciaBaja(); // true si existe y queda poco
                %><%-- Fin del bloque Java --%>
                <div class="paciente fila-tabla <%= baja ? "fila-alerta" : "" %>"><%-- Fila; amarilla si hay poca existencia --%>
                    <div style="width: 35%; display: flex; align-items: center; gap: 10px;"><%-- Celda de medicamento --%>
                        <span class="num" <%= baja ? "style=\"background:#fef08a;color:#854d0e;\"" : "" %>><%= i + 1 %></span><%-- Número (amarillo si hay poca existencia) --%>
                        <div><%-- Bloque de texto --%>
                            <strong><%= item.getDescripcion() %></strong><%-- Nombre del medicamento --%>
                            <p><%= item.getTipo() %></p><%-- Tipo de acción --%>
                        </div><%-- Fin del bloque de texto --%>
                    </div><%-- Fin de la celda --%>
                    <span style="width: 15%; text-align: center;"><%= item.getDosis() != null ? item.getDosis() : "—" %></span><%-- Dosis o guion --%>
                    <span style="width: 18%; text-align: center;"><%= item.getFrecuencia() != null ? item.getFrecuencia() : "—" %></span><%-- Frecuencia o guion --%>
                    <strong style="width: 15%; text-align: center;"><%= item.getCantidad() %></strong><%-- Cantidad recetada --%>
                    <div style="width: 17%; text-align: right;"><%-- Celda de existencia --%>
                        <% if (stock == null) { %><%-- Si no está en el inventario --%>
                            <span class="tag media">● N/D</span><%-- No disponible --%>
                        <% } else { %><%-- Si sí está en el inventario --%>
                            <span class="tag <%= baja ? "media" : "baja" %>">● <%= baja ? "BAJA" : "OK" %> (<%= stock.getCantidad() %>)</span><%-- Estado y cantidad disponible --%>
                        <% } %><%-- Fin del if/else --%>
                    </div><%-- Fin de la celda --%>
                </div><%-- Fin de la fila --%>
                <% } %><%-- Fin del for --%>
            </div><%-- Fin de la lista --%>

            <% if (bajas > 0) { %><%-- Si hay medicamentos con existencia baja --%>
            <div class="alerta-amarilla fila-space"><%-- Aviso amarillo --%>
                <span>⚠️ Hay <%= bajas %> medicamento(s) con existencia baja en inventario.</span><%-- Texto del aviso --%>
                <a href="index.jsp?vista=farmacia&inv=1" style="color: #854d0e; font-weight: bold; text-decoration: none;">Ver inventario</a><%-- Enlace al inventario --%>
            </div><%-- Fin del aviso --%>
            <% } %><%-- Fin del if --%>

            <div class="fila-space" style="margin-top: 20px;"><%-- Fila final --%>
                <small style="color: #64748b;">dequeue() despacha la receta más antigua.</small><%-- Nota explicativa --%>
                <form method="post" action="farmacia"><%-- Formulario que envía a FarmaciaServlet --%>
                    <input type="hidden" name="accion" value="despachar"><%-- Acción: despachar --%>
                    <button type="submit" class="btn-azul">✓ Confirmar entrega</button><%-- Despacha la receta --%>
                </form><%-- Fin del formulario --%>
            </div><%-- Fin de la fila final --%>
            <% } %><%-- Fin de los tres casos --%>
        </section><%-- Fin de la columna derecha --%>
    </div><%-- Fin de las columnas --%>
</main><%-- Fin del contenedor principal --%>
