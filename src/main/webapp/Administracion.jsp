<%@ page contentType="text/html;charset=UTF-8" language="java" %><%-- Página HTML en UTF-8 escrita con Java --%>
<%@ page import="mx.edu.utez.int_nelida.SigouamStore" %><%-- Importa el almacén de datos en memoria --%>
<%@ page import="mx.edu.utez.int_nelida.Adicionales.*" %><%-- Importa modelos y estructuras propias --%>
<%-- Preparación de datos del catálogo de medicamentos --%>
<% // Bloque Java que prepara los datos
    SigouamStore.inicializar(application); // Asegura que las estructuras existan
    Lista<Medicamento> meds = SigouamStore.medicamentos(application); // Catálogo de medicamentos
    int total = meds.tamanio(); // Total de medicamentos
    int bajas = 0; // Contador de existencias bajas
    for (int i = 0; i < total; i++) { // Recorre el catálogo
        if (meds.obtener(i).esExistenciaBaja()) { // Si tiene existencia baja
            bajas++; // La cuenta
        }
    }

    String editId = request.getParameter("edit"); // Id del medicamento a editar (si viene en la URL)
    Medicamento editando = null; // Medicamento que se está editando
    if (editId != null) { // Si se pidió editar
        try { // Intenta buscarlo
            editando = SigouamStore.buscarMedicamentoPorId(application, Integer.parseInt(editId)); // Lo busca por id con búsqueda binaria
        } catch (Exception ignored) { // Si el id no es válido no edita
        }
    }

    String orden = request.getParameter("orden"); // Campo por el que se ordena
    if (orden == null || orden.isEmpty()) { // Si no viene
        orden = "id"; // Por defecto ordena por id
    }
    boolean ascendente = !"desc".equals(request.getParameter("dir")); // true si es ascendente
    String buscar = request.getParameter("buscar"); // Texto a buscar
    boolean buscando = buscar != null && !buscar.trim().isEmpty(); // true si se está buscando

    Medicamento[] filas; // Medicamentos que se van a mostrar
    if (buscando) { // Si se está buscando
        filas = SigouamStore.buscarMedicamentosPorPrefijo(application, buscar); // Búsqueda binaria por inicio del nombre
    } else { // Si no
        filas = SigouamStore.medicamentosOrdenados(application, orden, ascendente); // Catálogo ordenado con MergeSort
    }
    String buscarTexto = buscando ? SigouamStore.escHtml(buscar.trim()) : ""; // Texto buscado escapado para mostrarlo
%><%-- Fin del bloque Java --%>

<main class="contenedor"><%-- Contenedor principal de la vista --%>
    <%-- Encabezado de la sección --%>
    <div class="titulo-seccion"><%-- Encabezado de la sección --%>
        <div><%-- Bloque de títulos --%>
            <small class="verde">● Servicio operativo <span style="color:#64748b; font-weight:normal;">· Catálogo de medicamentos</span></small><%-- Estado del servicio --%>
            <h2>Administración</h2><%-- Título de la vista --%>
        </div><%-- Fin del bloque de títulos --%>
        <span class="pill-info">Medicamentos</span><%-- Etiqueta de la sección --%>
    </div><%-- Fin del encabezado --%>

    <%-- Tarjetas de resumen --%>
    <div id="resumenMedicamentos" class="fila-space gap" style="margin-bottom: 20px;"><%-- Fila de tarjetas de resumen --%>
        <div class="tarjeta" style="flex: 1;"><%-- Tarjeta de medicamentos --%>
            <div class="fila-space"><%-- Fila del título --%>
                <small style="color: #64748b;">Medicamentos</small><%-- Título --%>
            </div><%-- Fin de la fila --%>
            <h2 style="margin: 6px 0;"><%= total %></h2><%-- Total de medicamentos --%>
        </div><%-- Fin de la tarjeta --%>
        <div class="tarjeta" style="flex: 1;"><%-- Tarjeta de pacientes en espera --%>
            <div class="fila-space"><%-- Fila del título --%>
                <small style="color: #64748b;">En espera (triage)</small><%-- Título --%>
            </div><%-- Fin de la fila --%>
            <h2 style="margin: 6px 0;"><%= SigouamStore.colaTriage(application).tamanio() %></h2><%-- Pacientes en triage --%>
        </div><%-- Fin de la tarjeta --%>
        <div class="tarjeta" style="flex: 1;"><%-- Tarjeta de recetas --%>
            <div class="fila-space"><%-- Fila del título --%>
                <small style="color: #64748b;">Recetas pendientes</small><%-- Título --%>
            </div><%-- Fin de la fila --%>
            <h2 style="margin: 6px 0;"><%= SigouamStore.colaFarmacia(application).tamanio() %></h2><%-- Recetas pendientes --%>
        </div><%-- Fin de la tarjeta --%>
        <div class="tarjeta" style="flex: 1;"><%-- Tarjeta de atendidos --%>
            <div class="fila-space"><%-- Fila del título --%>
                <small style="color: #64748b;">Atendidos hoy</small><%-- Título --%>
            </div><%-- Fin de la fila --%>
            <h2 style="margin: 6px 0;"><%= SigouamStore.atendidosDia(application) %></h2><%-- Atendidos hoy --%>
        </div><%-- Fin de la tarjeta --%>
    </div><%-- Fin de la fila de tarjetas --%>

    <div class="columnas"><%-- Contenedor de dos columnas --%>
        <%-- Columna derecha en DOM: tabla de medicamentos --%>
        <section id="tablaMedicamentos" class="tarjeta col-der"><%-- Columna de la tabla --%>
            <div class="sub-tabs"><%-- Sub-pestañas --%>
                <button class="sub-tab activo" type="button">Medicamentos</button><%-- Pestaña de medicamentos --%>
            </div><%-- Fin de las sub-pestañas --%>

            <div class="fila-space gap" style="margin-top:15px; align-items:flex-end;"><%-- Fila de búsqueda y orden --%>
                <form method="get" action="index.jsp" id="formBuscarCatalogo"<%-- Formulario de búsqueda --%>
                      class="fila-space gap" style="flex:1; align-items:flex-end;"><%-- Estilos del formulario --%>
                    <input type="hidden" name="vista" value="admin"><%-- Mantiene la vista de administración --%>
                    <div style="flex:1;"><%-- Bloque del campo --%>
                        <label>Buscar por nombre</label><%-- Etiqueta de búsqueda --%>
                        <input type="text" name="buscar"<%-- Campo de búsqueda --%>
                               value="<%= buscarTexto %>"<%-- Texto buscado --%>
                               placeholder="Ej. para, atorva..."><%-- Texto de ayuda --%>
                    </div><%-- Fin del bloque --%>
                    <button type="submit" class="btn-azul">Buscar</button><%-- Botón buscar --%>
                    <a id="limpiarBusqueda"<%-- Enlace para limpiar la búsqueda --%>
                       href="index.jsp?vista=admin"<%-- Vuelve a la vista sin búsqueda --%>
                       class="btn-outline"<%-- Estilo de botón --%>
                       style="text-decoration:none;padding:8px 12px;border-radius: 6px;display:<%= buscando ? "inline-block" : "none" %>;"><%-- Visible solo si se está buscando --%>
                        Limpiar<%-- Texto del enlace --%>
                    </a><%-- Fin del enlace --%>
                </form><%-- Fin del formulario --%>

                <form method="get" action="index.jsp" id="formOrden"<%-- Formulario de orden --%>
                      class="fila-space gap" style="align-items:flex-end;"><%-- Estilos del formulario --%>
                    <input type="hidden" name="vista" value="admin"><%-- Mantiene la vista de administración --%>
                    <div><%-- Bloque del campo --%>
                        <label>Ordenar por</label><%-- Etiqueta del orden --%>
                        <select name="orden"><%-- Lista de campos --%>
                            <option value="id" <%= "id".equals(orden) ? "selected" : "" %>>ID</option><%-- Por id --%>
                            <option value="nombre" <%= "nombre".equals(orden) ? "selected" : "" %>>Nombre</option><%-- Por nombre --%>
                            <option value="cantidad" <%= "cantidad".equals(orden) ? "selected" : "" %>>Cantidad</option><%-- Por cantidad --%>
                            <option value="caducidad" <%= "caducidad".equals(orden) ? "selected" : "" %>>Caducidad</option><%-- Por caducidad --%>
                        </select><%-- Fin de la lista --%>
                    </div><%-- Fin del bloque --%>
                    <div><%-- Bloque de la dirección --%>
                        <label>&nbsp;</label><%-- Etiqueta vacía para alinear --%>
                        <select name="dir"><%-- Lista de dirección --%>
                            <option value="asc" <%= ascendente ? "selected" : "" %>>Ascendente</option><%-- Ascendente --%>
                            <option value="desc" <%= !ascendente ? "selected" : "" %>>Descendente</option><%-- Descendente --%>
                        </select><%-- Fin de la lista --%>
                    </div><%-- Fin del bloque --%>
                </form><%-- Fin del formulario --%>
            </div><%-- Fin de la fila --%>

            <% if (buscando) { %><%-- Si se está buscando --%>
                <div class="dato-box" style="margin-top:10px; font-size: 12px;"><%-- Caja de resultados --%>
                    <%= filas.length %> resultado(s) para "<strong><%= buscarTexto %></strong>" · catálogo ordenado por nombre con Merge Sort y buscado con búsqueda binaria<%-- Número de resultados y texto buscado --%>
                </div><%-- Fin de la caja --%>
            <% } %><%-- Fin del if --%>

            <div class="fila-tabla encabezado-tabla" style="margin-top:15px;"><%-- Encabezado de la tabla --%>
                <span style="width: 8%;">ID</span><%-- Columna de id --%>
                <span style="width: 28%;">NOMBRE</span><%-- Columna de nombre --%>
                <span style="width: 18%;">CATEGORÍA</span><%-- Columna de categoría --%>
                <span style="width: 14%; text-align:center;">CANTIDAD</span><%-- Columna de cantidad --%>
                <span style="width: 16%;">CADUCIDAD</span><%-- Columna de caducidad --%>
                <span style="width: 16%; text-align: right;">ACCIONES</span><%-- Columna de acciones --%>
            </div><%-- Fin del encabezado --%>

            <div class="lista-pacientes" id="resultadosCatalogo"><%-- Lista de medicamentos --%>
                <% if (total == 0) { %><%-- Si no hay medicamentos --%>
                    <div class="dato-box">No hay medicamentos. Agrega el primero.</div><%-- Aviso de catálogo vacío --%>
                <% } else if (filas.length == 0) { %><%-- Si la búsqueda no encontró nada --%>
                    <div class="dato-box">Ningún medicamento empieza con ese texto.</div><%-- Aviso de sin resultados --%>
                <% } %><%-- Fin del if --%>
                <% // Bloque Java
                    for (int i = 0; i < filas.length; i++) { // Recorre los medicamentos
                        Medicamento m = filas[i]; // Medicamento actual
                %><%-- Fin del bloque Java --%>
                    <div class="paciente fila-tabla <%= m.esExistenciaBaja() ? "fila-alerta" : "" %>"><%-- Fila (resaltada si tiene existencia baja) --%>
                        <span style="width: 8%; color:#64748b;">#<%= m.getId() %></span><%-- Id --%>
                        <strong style="width: 28%;"><%= SigouamStore.escHtml(m.getNombre()) %></strong><%-- Nombre --%>
                        <span style="width: 18%;"><%= SigouamStore.escHtml(m.getCategoria()) %></span><%-- Categoría --%>
                        <span style="width: 14%; text-align:center;"><%-- Columna de cantidad --%>
                            <strong><%= m.getCantidad() %></strong><%-- Cantidad --%>
                            <% if (m.esExistenciaBaja()) { %><%-- Si tiene existencia baja --%>
                                <span class="tag media">BAJA</span><%-- Etiqueta BAJA --%>
                            <% } %><%-- Fin del if --%>
                        </span><%-- Fin de la columna --%>
                        <span style="width: 16%;"><%= SigouamStore.escHtml(m.getCaducidad()) %></span><%-- Caducidad --%>
                        <div style="width: 16%; text-align: right;"><%-- Columna de acciones --%>
                            <a class="btn-mini link-editar-medicamento" href="index.jsp?vista=admin&edit=<%= m.getId() %>">✏️</a><%-- Botón para editar --%>
                            <form method="post" action="medicamento"<%-- Formulario para eliminar --%>
                                  class="formEliminarMedicamento"<%-- Clase que usa el JavaScript --%>
                                  style="display:inline;"><%-- En la misma línea --%>
                                <input type="hidden" name="accion" value="eliminar"><%-- Acción eliminar --%>
                                <input type="hidden" name="id" value="<%= m.getId() %>"><%-- Id del medicamento --%>
                                <button type="submit" class="btn-mini rojo">🗑</button><%-- Botón para eliminar --%>
                            </form><%-- Fin del formulario --%>
                        </div><%-- Fin de la columna --%>
                    </div><%-- Fin de la fila --%>
                <% } %><%-- Fin del for --%>
            </div><%-- Fin de la lista --%>

            <div class="fila-space" style="margin-top: 15px;"><%-- Fila del botón --%>
                <a href="index.jsp?vista=farmacia&inv=1" class="btn-outline" style="border-radius: 6px;text-decoration:none;padding:8px 12px;">Ver en Farmacia</a><%-- Enlace al inventario de farmacia --%>
            </div><%-- Fin de la fila --%>
        </section><%-- Fin de la columna de la tabla --%>

        <%-- Columna del formulario de medicamentos --%>
        <section class="tarjeta col-izq"><%-- Columna del formulario --%>
            <h3 id="tituloFormulario"><%-- Título del formulario --%>
                <%= editando != null ? "Editar medicamento #" + editando.getId() : "Nuevo medicamento" %><%-- Editar o nuevo medicamento --%>
            </h3><%-- Fin del título --%>
            <small>Registro del catálogo para farmacia</small><%-- Descripción --%>

            <form method="post" action="medicamento" id="formMedicamento"><%-- Formulario que envía a /medicamento --%>
                <input type="hidden" name="accion" value="<%= editando != null ? "actualizar" : "crear" %>"><%-- Acción: actualizar si edita, crear si es nuevo --%>
                <% if (editando != null) { %><%-- Si se está editando --%>
                    <input type="hidden" name="id" value="<%= editando.getId() %>"><%-- Id del medicamento editado --%>
                <% } %><%-- Fin del if --%>

                <label><strong>Nombre</strong></label><%-- Etiqueta del nombre --%>
                <input type="text" name="nombre" required<%-- Campo del nombre --%>
                       value="<%= editando != null ? SigouamStore.escHtml(editando.getNombre()) : "" %>"<%-- Nombre actual si se está editando --%>
                       placeholder="Nombre del medicamento"><%-- Texto de ayuda --%>

                <div class="fila-space gap"><%-- Fila de cantidad y categoría --%>
                    <div style="flex: 1;"><%-- Columna de cantidad --%>
                        <label>Cantidad</label><%-- Etiqueta de cantidad --%>
                        <input type="number" name="cantidad" min="0" required<%-- Campo de cantidad (mínimo 0) --%>
                               value="<%= editando != null ? editando.getCantidad() : "0" %>"><%-- Cantidad actual o 0 --%>
                    </div><%-- Fin de la columna --%>
                    <div style="flex: 1;"><%-- Columna de categoría --%>
                        <label>Categoría</label><%-- Etiqueta de categoría --%>
                        <input type="text" name="categoria"<%-- Campo de categoría --%>
                               value="<%= editando != null ? SigouamStore.escHtml(editando.getCategoria()) : "" %>"<%-- Categoría actual si se está editando --%>
                               placeholder="Analgésico, etc."><%-- Texto de ayuda --%>
                    </div><%-- Fin de la columna --%>
                </div><%-- Fin de la fila --%>

                <label>Caducidad</label><%-- Etiqueta de caducidad --%>
                <input type="text" name="caducidad"<%-- Campo de caducidad --%>
                       value="<%= editando != null ? SigouamStore.escHtml(editando.getCaducidad()) : "" %>"<%-- Caducidad actual si se está editando --%>
                       placeholder="AAAA-MM-DD"><%-- Formato esperado --%>

                <div class="dato-box" style="margin: 12px 0; font-size: 11px; color: #475569;"><%-- Caja de nota --%>
                    Existencia ≤ 50 se marca como baja en Farmacia.<%-- Regla de existencia baja --%>
                </div><%-- Fin de la caja --%>

                <div class="fila-botones"><%-- Fila de botones --%>
                    <% if (editando != null) { %><%-- Si se está editando --%>
                        <a id="cancelarEdicion" href="index.jsp?vista=admin" class="btn-outline" style="text-decoration:none;padding:10px 14px;">Cancelar</a><%-- Botón para cancelar la edición --%>
                    <% } %><%-- Fin del if --%>
                    <button type="submit" id="botonGuardar" class="btn-azul"><%-- Botón para guardar --%>
                        <%= editando != null ? "Guardar cambios" : "Guardar medicamento" %><%-- Texto según si edita o crea --%>
                    </button><%-- Fin del botón --%>
                </div><%-- Fin de la fila --%>
            </form><%-- Fin del formulario --%>

            <% // Bloque Java
                String errorMedicamento = (String) session.getAttribute("errorMedicamento"); // Error de la última acción
                session.removeAttribute("errorMedicamento"); // Lo borra para que no se repita
            %><%-- Fin del bloque Java --%>

            <% if (errorMedicamento != null) { %><%-- Si hubo error --%>
                <div class="mensaje-error fila-botones"><%-- Caja de error --%>
                    <%= SigouamStore.escHtml(errorMedicamento) %><%-- Texto del error escapado --%>
                </div><%-- Fin de la caja --%>
            <% } %><%-- Fin del if --%>

            <div id="mensajeMedicamento" style="display: none; margin-top: 20px"></div><%-- Espacio para mensajes del JavaScript --%>
        </section><%-- Fin de la columna del formulario --%>
    </div><%-- Fin de las columnas --%>
</main><%-- Fin del contenedor principal --%>
