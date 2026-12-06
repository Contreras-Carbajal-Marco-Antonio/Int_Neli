<%@ page contentType="text/html;charset=UTF-8" language="java" %><%-- Página HTML en UTF-8 escrita con Java --%>
<%@ page import="mx.edu.utez.int_nelida.SigouamStore" %><%-- Importa el almacén de datos en memoria --%>
<%@ page import="mx.edu.utez.int_nelida.Adicionales.*" %><%-- Importa modelos y estructuras propias --%>
<% // Bloque Java que prepara los datos de la página
    SigouamStore.inicializar(application); // Asegura que las estructuras existan
    String vista = request.getParameter("vista"); // Lee qué pestaña se quiere ver
    if (vista == null || vista.isEmpty()) { // Si no se indicó vista
        vista = "triage"; // Muestra triage por defecto
    }
    Cola<Receta> colaFarm = SigouamStore.colaFarmacia(application); // Obtiene la cola de farmacia
    int recetasPendientes = colaFarm.tamanio(); // Cuenta las recetas pendientes
%><%-- Fin del bloque Java --%>
<!DOCTYPE html><%-- Declara documento HTML5 --%>
<html lang="es"><%-- Raíz del documento en español --%>
<head><%-- Encabezado del documento --%>
    <meta charset="UTF-8"><%-- Codificación de caracteres --%>
    <title>SIGOUAM - Sistema Hospitalario</title><%-- Título de la pestaña del navegador --%>
    <link rel="stylesheet" href="Css/Style.css"><%-- Hoja de estilos --%>
</head><%-- Fin del encabezado --%>
<body><%-- Cuerpo visible de la página --%>

<header class="top-bar"><%-- Barra superior azul --%>
    <div><%-- Bloque del título --%>
        <h1>SIGOUAM</h1><%-- Nombre del sistema --%>
        <small>Sistema de Gestión Operativa de Urgencias y Atención Médica</small><%-- Nombre completo --%>
    </div><%-- Fin del bloque del título --%>
    <span class="badge-header">Hospital General - Urgencias</span><%-- Etiqueta del área --%>
</header><%-- Fin de la barra superior --%>

<div class="sub-bar"><%-- Barra de navegación --%>
    <nav class="tabs"><%-- Pestañas de módulos; la activa recibe la clase "activo" --%>
        <a href="index.jsp?vista=triage" class="<%= "triage".equals(vista) ? "activo" : "" %>">Triage</a><%-- Pestaña Triage --%>
        <a href="index.jsp?vista=consultorio" class="<%= "consultorio".equals(vista) ? "activo" : "" %>">Consultorio Médico</a><%-- Pestaña Consultorio --%>
        <a href="index.jsp?vista=historial" class="<%= "historial".equals(vista) ? "activo" : "" %>">Historial</a><%-- Pestaña Historial --%>
        <a href="index.jsp?vista=farmacia" class="<%= "farmacia".equals(vista) ? "activo" : "" %>">Módulo Farmacia</a><%-- Pestaña Farmacia --%>
        <a href="index.jsp?vista=admin" class="<%= "admin".equals(vista) ? "activo" : "" %>">Administración</a><%-- Pestaña Administración --%>
    </nav><%-- Fin de las pestañas --%>
    <div><%-- Contador a la derecha --%>
        <span>Atendidos hoy: <%= SigouamStore.atendidosDia(application) %></span><%-- Muestra pacientes atendidos hoy --%>
    </div><%-- Fin del contador --%>
</div><%-- Fin de la barra de navegación --%>

<% if ("triage".equals(vista)) { %><%-- Si la vista es triage --%>
    <jsp:include page="Triage.jsp" /><%-- Incluye la página de triage --%>
<% } else if ("farmacia".equals(vista)) { %><%-- Si la vista es farmacia --%>
    <jsp:include page="Farmacia.jsp" /><%-- Incluye la página de farmacia --%>
<% } else if ("admin".equals(vista)) { %><%-- Si la vista es administración --%>
    <jsp:include page="Administracion.jsp" /><%-- Incluye la página de administración --%>
<% } else if ("historial".equals(vista)) { %><%-- Si la vista es historial --%>
    <jsp:include page="Historial.jsp" /><%-- Incluye la página de historial --%>
<% } else { %><%-- Cualquier otra vista --%>
    <jsp:include page="Consultorio_Medico.jsp" /><%-- Incluye la página de consultorio --%>
<% } %><%-- Fin de la selección de vista --%>

<footer class="footer-farmacia"><%-- Pie con estado de farmacia --%>
    <div><%-- Bloque de texto --%>
        <strong>Estado de farmacia</strong><br><%-- Título del pie --%>
        <small><%= recetasPendientes %> recetas pendientes de despacho</small><%-- Número de recetas en cola --%>
    </div><%-- Fin del bloque de texto --%>
    <div><%-- Bloque de acciones --%>
        <span class="tag baja">● FARMACIA OPERATIVA</span><%-- Indicador verde de estado --%>
        <a href="index.jsp?vista=farmacia" class="btn-outline" style="text-decoration:none; padding:8px 14px;">Ver módulo de farmacia →</a><%-- Enlace a farmacia --%>
    </div><%-- Fin del bloque de acciones --%>
</footer><%-- Fin del pie --%>

</body><%-- Fin del cuerpo --%>
</html><%-- Fin del documento --%>
