<%@ page contentType="text/html;charset=UTF-8" language="java" %><%-- Página HTML en UTF-8 escrita con Java --%>
<%@ page import="mx.edu.utez.int_nelida.SigouamStore" %><%-- Importa el almacén de datos en memoria --%>
<%@ page import="mx.edu.utez.int_nelida.Adicionales.*" %><%-- Importa modelos y estructuras propias --%>
<% // Bloque Java que prepara los datos de la página
    SigouamStore.inicializar(application); // Asegura que las estructuras existan
    Lista<Medicamento> meds = SigouamStore.medicamentos(application); // Catálogo de medicamentos
    int total = meds.tamanio(); // Total de medicamentos
    int bajas = 0; // Contador de existencia baja
    for (int i = 0; i < total; i++) { // Recorre el catálogo
        if (meds.obtener(i).esExistenciaBaja()) bajas++; // Cuenta los que tienen existencia baja
    }

    String editId = request.getParameter("edit"); // Id del medicamento a editar (si viene en la URL)
    Medicamento editando = null; // Medicamento en edición (null = modo alta)
    if (editId != null) { // Si se pidió editar
        try { // Intenta convertir el id
            editando = SigouamStore.buscarMedicamentoPorId(application, Integer.parseInt(editId)); // Lo busca con búsqueda binaria
        } catch (Exception ignored) {} // Si el id no es válido, se ignora
    }

    // Ordenamiento (MergeSort) y búsqueda (BusquedaBinaria)
    String orden = request.getParameter("orden"); // Campo por el que se ordena
    if (orden == null || orden.isEmpty()) orden = "id"; // Por defecto ordena por id
    boolean ascendente = !"desc".equals(request.getParameter("dir")); // Ascendente salvo que se pida "desc"
    String buscar = request.getParameter("buscar"); // Texto a buscar
    boolean buscando = buscar != null && !buscar.trim().isEmpty(); // true si hay texto de búsqueda

    Medicamento[] filas; // Medicamentos que se mostrarán en la tabla
    if (buscando) { // Si hay búsqueda
        filas = SigouamStore.buscarMedicamentosPorPrefijo(application, buscar); // Resultados de la búsqueda binaria
    } else { // Si no hay búsqueda
        filas = SigouamStore.medicamentosOrdenados(application, orden, ascendente); // Catálogo ordenado con MergeSort
    }
    String buscarTexto = buscando ? buscar.trim().replace("&", "&amp;").replace("\"", "&quot;").replace("<", "&lt;") : ""; // Texto escapado para mostrarlo en HTML de forma segura
%>

<main class="contenedor"><%-- Contenedor principal de la vista --%>

    <div class="titulo-seccion"><%-- Encabezado de la sección --%>
        <div><%-- Bloque de títulos --%>
            <small class="verde">● Servicio operativo <span style="color:#64748b; font-weight:normal;">· Catálogo de medicamentos</span></small><%-- Estado del servicio --%>
            <h2>Administración</h2><%-- Título de la vista --%>
        </div><%-- Fin del bloque de títulos --%>
        <span class="pill-info">Medicamentos</span><%-- Descripción del módulo --%>
    </div><%-- Fin del encabezado --%>

    <div id="resumenMedicamentos" class="fila-space gap" style="margin-bottom: 20px;"><%-- Fila de tarjetas de resumen --%>
        <div class="tarjeta" style="flex: 1;"><%-- Tarjeta: medicamentos --%>
            <div class="fila-space"><%-- Fila del título --%>
                <small style="color: #64748b;">Medicamentos</small><%-- Etiqueta --%>
            </div><%-- Fin de la fila --%>
            <h2 style="margin: 6px 0;"><%= total %></h2><%-- Total de medicamentos --%>
        </div><%-- Fin de la tarjeta --%>
        <div class="tarjeta" style="flex: 1;"><%-- Tarjeta: triage --%>
            <div class="fila-space"><%-- Fila del título --%>
                <small style="color: #64748b;">En espera (triage)</small><%-- Etiqueta --%>
            </div><%-- Fin de la fila --%>
            <h2 style="margin: 6px 0;"><%= SigouamStore.colaTriage(application).tamanio() %></h2><%-- Pacientes en la cola de triage --%>
        </div><%-- Fin de la tarjeta --%>
        <div class="tarjeta" style="flex: 1;"><%-- Tarjeta: recetas --%>
            <div class="fila-space"><%-- Fila del título --%>
                <small style="color: #64748b;">Recetas pendientes</small><%-- Etiqueta --%>
            </div><%-- Fin de la fila --%>
            <h2 style="margin: 6px 0;"><%= SigouamStore.colaFarmacia(application).tamanio() %></h2><%-- Recetas en la cola de farmacia --%>
        </div><%-- Fin de la tarjeta --%>
        <div class="tarjeta" style="flex: 1;"><%-- Tarjeta: atendidos --%>
            <div class="fila-space"><%-- Fila del título --%>
                <small style="color: #64748b;">Atendidos hoy</small><%-- Etiqueta --%>
            </div><%-- Fin de la fila --%>
            <h2 style="margin: 6px 0;"><%= SigouamStore.atendidosDia(application) %></h2><%-- Consultas finalizadas hoy --%>
        </div><%-- Fin de la tarjeta --%>
    </div><%-- Fin de la fila de tarjetas --%>

    <div class="columnas"><%-- Contenedor de dos columnas --%>

        <section id="tablaMedicamentos" class="tarjeta col-der"><%-- Columna con la tabla de medicamentos --%>
            <div class="sub-tabs"><%-- Barra de sub-pestañas --%>
                <button class="sub-tab activo" type="button">Medicamentos</button><%-- Única sub-pestaña (activa) --%>
            </div><%-- Fin de la barra --%>

            <div class="fila-space gap" style="margin-top:15px; align-items:flex-end;"><%-- Fila de búsqueda y orden --%>
                <form method="get" action="index.jsp" class="fila-space gap" style="flex: 1; align-items:flex-end;"><%-- Formulario de búsqueda --%>
                    <input type="hidden" name="vista" value="admin"><%-- Mantiene la vista admin --%>
                    <div style="flex: 1;"><%-- Bloque del campo --%>
                        <label>Buscar por nombre</label><%-- Etiqueta --%>
                        <input type="text" name="buscar" value="<%= buscarTexto %>" placeholder="Ej. para, atorva..."><%-- Campo de búsqueda (conserva lo escrito) --%>
                    </div><%-- Fin del bloque --%>
                    <button type="submit" class="btn-azul">Buscar</button><%-- Ejecuta la búsqueda --%>
                    <% if (buscando) { %><%-- Si hay búsqueda activa --%>
                        <a href="index.jsp?vista=admin" class="btn-outline" style="text-decoration:none;padding:8px 12px;">Limpiar</a><%-- Quita el filtro --%>
                    <% } %><%-- Fin del if --%>
                </form><%-- Fin del formulario de búsqueda --%>
                <form method="get" action="index.jsp" class="fila-space gap" style="align-items:flex-end;"><%-- Formulario de orden --%>
                    <input type="hidden" name="vista" value="admin"><%-- Mantiene la vista admin --%>
                    <div><%-- Bloque del campo de orden --%>
                        <label>Ordenar por</label><%-- Etiqueta --%>
                        <select name="orden" onchange="this.form.submit()"><%-- Al cambiar se envía el formulario --%>
                            <option value="id" <%= "id".equals(orden) ? "selected" : "" %>>ID</option><%-- Ordenar por id --%>
                            <option value="nombre" <%= "nombre".equals(orden) ? "selected" : "" %>>Nombre</option><%-- Ordenar por nombre --%>
                            <option value="cantidad" <%= "cantidad".equals(orden) ? "selected" : "" %>>Cantidad</option><%-- Ordenar por cantidad --%>
                            <option value="caducidad" <%= "caducidad".equals(orden) ? "selected" : "" %>>Caducidad</option><%-- Ordenar por caducidad --%>
                        </select><%-- Fin de la lista --%>
                    </div><%-- Fin del bloque --%>
                    <div><%-- Bloque de dirección --%>
                        <label>&nbsp;</label><%-- Etiqueta vacía para alinear --%>
                        <select name="dir" onchange="this.form.submit()"><%-- Al cambiar se envía el formulario --%>
                            <option value="asc" <%= ascendente ? "selected" : "" %>>Ascendente</option><%-- Orden ascendente --%>
                            <option value="desc" <%= !ascendente ? "selected" : "" %>>Descendente</option><%-- Orden descendente --%>
                        </select><%-- Fin de la lista --%>
                    </div><%-- Fin del bloque --%>
                </form><%-- Fin del formulario de orden --%>
            </div><%-- Fin de la fila --%>

            <% if (buscando) { %><%-- Si hay búsqueda activa --%>
                <div class="dato-box" style="margin-top:10px; font-size: 12px;"><%-- Caja de resultados --%>
                    <%= filas.length %> resultado(s) para "<strong><%= buscarTexto %></strong>" · catálogo ordenado por nombre con Merge Sort y buscado con búsqueda binaria<%-- Resumen de la búsqueda --%>
                </div><%-- Fin de la caja --%>
            <% } %><%-- Fin del if --%>

            <div class="fila-tabla encabezado-tabla" style="margin-top:15px;"><%-- Encabezados de la tabla --%>
                <span style="width: 8%;">ID</span><%-- Columna id --%>
                <span style="width: 28%;">NOMBRE</span><%-- Columna nombre --%>
                <span style="width: 18%;">CATEGORÍA</span><%-- Columna categoría --%>
                <span style="width: 14%; text-align:center;">CANTIDAD</span><%-- Columna cantidad --%>
                <span style="width: 16%;">CADUCIDAD</span><%-- Columna caducidad --%>
                <span style="width: 16%; text-align: right;">ACCIONES</span><%-- Columna de botones --%>
            </div><%-- Fin de encabezados --%>

            <div class="lista-pacientes"><%-- Lista de medicamentos --%>
                <% if (total == 0) { %><%-- Si el catálogo está vacío --%>
                    <div class="dato-box">No hay medicamentos. Agrega el primero.</div><%-- Mensaje de catálogo vacío --%>
                <% } else if (filas.length == 0) { %><%-- Si la búsqueda no encontró nada --%>
                    <div class="dato-box">Ningún medicamento empieza con ese texto.</div><%-- Mensaje sin resultados --%>
                <% } %><%-- Fin del if --%>
                <% for (int i = 0; i < filas.length; i++) { // Recorre cada medicamento a mostrar
                    Medicamento m = filas[i]; // Medicamento actual
                %><%-- Fin del bloque Java --%>
                <div class="paciente fila-tabla <%= m.esExistenciaBaja() ? "fila-alerta" : "" %>"><%-- Fila; amarilla si hay poca existencia --%>
                    <span style="width: 8%; color:#64748b;">#<%= m.getId() %></span><%-- Id --%>
                    <strong style="width: 28%;"><%= m.getNombre() %></strong><%-- Nombre --%>
                    <span style="width: 18%;"><%= m.getCategoria() %></span><%-- Categoría --%>
                    <span style="width: 14%; text-align:center;"><%-- Celda de cantidad --%>
                        <strong><%= m.getCantidad() %></strong><%-- Cantidad --%>
                        <% if (m.esExistenciaBaja()) { %><span class="tag media">BAJA</span><% } %><%-- Etiqueta que explica por qué la fila está en amarillo --%>
                    </span><%-- Fin de la celda de cantidad --%>
                    <span style="width: 16%;"><%= m.getCaducidad() %></span><%-- Caducidad --%>
                    <div style="width: 16%; text-align: right;"><%-- Celda de acciones --%>
                        <a class="btn-mini" href="index.jsp?vista=admin&edit=<%= m.getId() %>">✏️</a><%-- Botón editar (recarga con ?edit=id) --%>
                        <form method="post" action="medicamento"
                              class="formEliminarMedicamento"
                              style="display:inline;">

                            <input type="hidden" name="accion" value="eliminar">
                            <input type="hidden" name="id" value="<%= m.getId() %>">

                            <button type="submit" class="btn-mini rojo">🗑</button>
                        </form>
                    </div><%-- Fin de la celda --%>
                </div><%-- Fin de la fila --%>
                <% } %><%-- Fin del for --%>
            </div><%-- Fin de la lista --%>

            <div class="fila-space" style="margin-top: 15px;"><%-- Fila inferior --%>
                <a href="index.jsp?vista=farmacia&inv=1" class="btn-outline" style="text-decoration:none;padding:8px 12px;">Ver en Farmacia</a><%-- Enlace al inventario de farmacia --%>
            </div><%-- Fin de la fila inferior --%>
        </section><%-- Fin de la columna de la tabla --%>

        <section class="tarjeta col-izq"><%-- Columna del formulario --%>
            <h3 id="tituloFormulario">
                <%= editando != null ? "Editar medicamento #" + editando.getId() : "Nuevo medicamento" %>
            </h3>><%-- Título según modo editar/crear --%>
            <small>Registro del catálogo para farmacia</small><%-- Descripción --%>

            <form method="post" action="medicamento" id="formMedicamento"><%-- Formulario que envía a MedicamentoServlet --%>
                <input type="hidden" name="accion" value="<%= editando != null ? "actualizar" : "crear" %>"><%-- Acción según el modo --%>
                <% if (editando != null) { %><%-- Si se está editando --%>
                    <input type="hidden" name="id" value="<%= editando.getId() %>"><%-- Envía el id del medicamento --%>
                <% } %><%-- Fin del if --%>

                <label><strong>Nombre</strong></label><%-- Etiqueta del nombre --%>
                <input type="text" name="nombre" required<%-- Campo obligatorio de nombre --%>
                       value="<%= editando != null ? editando.getNombre() : "" %>"<%-- Precarga el nombre al editar --%>
                       placeholder="Nombre del medicamento"><%-- Texto de ayuda --%>

                <div class="fila-space gap"><%-- Fila con cantidad y categoría --%>
                    <div style="flex: 1;"><%-- Columna de cantidad --%>
                        <label>Cantidad</label><%-- Etiqueta --%>
                        <input type="number" name="cantidad" min="0" required<%-- Campo numérico obligatorio --%>
                               value="<%= editando != null ? editando.getCantidad() : "0" %>"><%-- Precarga la cantidad (0 por defecto) --%>
                    </div><%-- Fin de la columna --%>
                    <div style="flex: 1;"><%-- Columna de categoría --%>
                        <label>Categoría</label><%-- Etiqueta --%>
                        <input type="text" name="categoria"<%-- Campo de categoría --%>
                               value="<%= editando != null ? editando.getCategoria() : "" %>"<%-- Precarga la categoría al editar --%>
                               placeholder="Analgésico, etc."><%-- Texto de ayuda --%>
                    </div><%-- Fin de la columna --%>
                </div><%-- Fin de la fila --%>

                <label>Caducidad</label><%-- Etiqueta de caducidad --%>
                <input type="text" name="caducidad"<%-- Campo de caducidad --%>
                       value="<%= editando != null ? editando.getCaducidad() : "" %>"<%-- Precarga la caducidad al editar --%>
                       placeholder="AAAA-MM-DD"><%-- Formato esperado --%>

                <div class="dato-box" style="margin: 12px 0; font-size: 11px; color: #475569;"><%-- Nota informativa --%>
                    Existencia ≤ 50 se marca como baja en Farmacia.<%-- Regla de existencia baja --%>
                </div><%-- Fin de la nota --%>

                <div class="fila-botones"><%-- Fila de botones --%>
                    <% if (editando != null) { %><%-- Si se está editando --%>
                        <a id="cancelarEdicion" href="index.jsp?vista=admin" class="btn-outline" style="text-decoration:none;padding:10px 14px;">Cancelar</a><%-- Cancela la edición --%>
                    <% } %><%-- Fin del if --%>
                    <button type="submit" id="botonGuardar" class="btn-azul">
                        <%= editando != null ? "Guardar cambios" : "Guardar medicamento" %>
                    </button><%-- Guarda (texto según el modo) --%>
                </div><%-- Fin de la fila de botones --%>
            </form><%-- Fin del formulario --%>
            <%
                String errorMedicamento =
                        (String) session.getAttribute("errorMedicamento");

                session.removeAttribute("errorMedicamento");
            %>

            <% if (errorMedicamento != null) { %>
            <div class="mensaje-error fila-botones">
                <%= errorMedicamento %>
            </div>
            <% } %>

            <div id="mensajeMedicamento" style="display: none;" class="fila-botones"></div>
        </section><%-- Fin de la columna del formulario --%>
    </div><%-- Fin de las columnas --%>
</main><%-- Fin del contenedor principal --%>

<script>
    const formulario = document.getElementById("formMedicamento");
    const mensaje = document.getElementById("mensajeMedicamento");

    async function actualizarVista() {
        const urlActual = window.location.pathname + window.location.search;

        const respuestaPagina = await fetch(urlActual);
        const html = await respuestaPagina.text();

        const documento = new DOMParser().parseFromString(html, "text/html");

        const resumenNuevo = documento.getElementById("resumenMedicamentos");
        const tablaNueva = documento.getElementById("tablaMedicamentos");

        document.getElementById("resumenMedicamentos").innerHTML =
            resumenNuevo.innerHTML;

        document.getElementById("tablaMedicamentos").innerHTML =
            tablaNueva.innerHTML;
    }

    formulario.addEventListener("submit", async function(event) {

        // Evitar que el navegador recargue la página.
        event.preventDefault();

        // Preparar los datos del formulario.
        const datos = new URLSearchParams(new FormData(formulario));

        for (const [nombre, valor] of datos.entries()) {
            console.log(nombre + " = " + valor);
        }

        try {
            const respuesta = await fetch(formulario.action, {
                method: "POST",
                headers: {
                    "X-Requested-With": "XMLHttpRequest",
                    "Content-Type": "application/x-www-form-urlencoded; charset=UTF-8"
                },
                body: datos.toString()
            });

            const resultado = await respuesta.json();
            console.log("Respuesta del servidor:", resultado);
            // Mostrar el mensaje recibido del Servlet.
            mensaje.style.display = "block";
            mensaje.textContent = resultado.mensaje;

            // Mostrar el mensaje recibido del Servlet.
            mensaje.style.display = "block";
            mensaje.textContent = resultado.mensaje;

            if (resultado.exito) {
                mensaje.className = "mensaje-exito";

                // Actualizar tarjetas y tabla
                await actualizarVista();

                // Limpiar los campos
                formulario.querySelector('[name="nombre"]').value = "";
                formulario.querySelector('[name="cantidad"]').value = "0";
                formulario.querySelector('[name="categoria"]').value = "";
                formulario.querySelector('[name="caducidad"]').value = "";

                // Volver al modo de registro
                formulario.querySelector('[name="accion"]').value = "crear";

                // Eliminar el ID si estábamos editando
                const idInput = formulario.querySelector('[name="id"]');
                if (idInput) idInput.remove();

                // Actualizar encabezado y botón
                document.getElementById("tituloFormulario").textContent =
                    "Nuevo medicamento";

                document.getElementById("botonGuardar").textContent =
                    "Guardar medicamento";

                // Quitar el enlace de cancelar edición
                const cancelar = document.getElementById("cancelarEdicion");
                if (cancelar) cancelar.remove();

                // Quitar el parámetro edit de la dirección
                const url = new URL(window.location.href);
                url.searchParams.delete("edit");
                window.history.replaceState({}, "", url);

                mensaje.textContent = "Medicamento guardado correctamente.";
            } else {
                mensaje.className = "mensaje-error";
            }

        } catch (error) {
            mensaje.style.display = "block";
            mensaje.className = "mensaje-error";
            mensaje.textContent =
                "No se pudo conectar con el servidor. Intenta más tarde.";
        }
    });

    document.addEventListener("submit", async function(event) {

        const formularioEliminar = event.target.closest(
            ".formEliminarMedicamento"
        );

        if (!formularioEliminar) return;

        event.preventDefault();

        // Confirmar eliminación
        const confirmar = confirm("¿Eliminar medicamento?");

        if (!confirmar) return;

        const datos = new URLSearchParams(
            new FormData(formularioEliminar)
        );

        try {
            const respuesta = await fetch(formularioEliminar.action, {
                method: "POST",
                headers: {
                    "X-Requested-With": "XMLHttpRequest",
                    "Content-Type": "application/x-www-form-urlencoded; charset=UTF-8"
                },
                body: datos.toString()
            });

            const resultado = await respuesta.json();

            if (resultado.exito) {
                await actualizarVista();
                alert("Medicamento eliminado correctamente.");
            } else {
                alert(resultado.mensaje);
            }

        } catch (error) {
            alert("No se pudo conectar con el servidor. Intenta más tarde.");
        }
    });
</script>
