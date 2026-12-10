<%@ page contentType="text/html;charset=UTF-8" language="java" %><%-- Página HTML en UTF-8 escrita con Java --%>
<%@ page import="mx.edu.utez.int_nelida.SigouamStore" %><%-- Importa el almacén de datos en memoria --%>
<%@ page import="mx.edu.utez.int_nelida.Adicionales.*" %><%-- Importa modelos y estructuras propias --%>
<%@ page import="mx.edu.utez.int_nelida.auth.*" %><%-- Importa las clases del login (Rol, Permisos) --%>
<%-- Inicialización de vista principal --%>
<% // Bloque Java que prepara la página
    SigouamStore.inicializar(application); // Asegura que las estructuras existan
    // AuthFilter ya garantiza que hay sesión con rol
    Rol rolSesion = (Rol) session.getAttribute(Permisos.SESION_ROL); // Rol del usuario que inició sesión
    String rol = rolSesion.getNombre(); // Nombre del rol
    String vista = request.getParameter("vista"); // Vista pedida en la URL
    if (vista == null || vista.isEmpty() || !Permisos.puedeVerVista(rol, vista)) { // Si no viene o el rol no puede verla
        vista = Permisos.vistaInicial(rol); // Usa la vista inicial del rol
    }
    Cola<Receta> colaFarm = SigouamStore.colaFarmacia(application); // Cola de recetas de farmacia
    int recetasPendientes = colaFarm.tamanio(); // Recetas pendientes
%><%-- Fin del bloque Java --%>
<!DOCTYPE html><%-- Documento HTML5 --%>
<html lang="es"><%-- Página en español --%>
<head><%-- Encabezado del documento --%>
    <meta charset="UTF-8"><%-- Codificación de caracteres --%>
    <title>SIGOUAM - Sistema Hospitalario</title><%-- Título de la pestaña --%>
    <link rel="stylesheet" href="Css/Style.css"><%-- Hoja de estilos del sistema --%>
</head><%-- Fin del encabezado --%>
<body><%-- Cuerpo de la página --%>

<%-- Barra superior --%>
<header class="top-bar"><%-- Barra superior azul --%>
    <div><%-- Bloque de títulos --%>
        <h1>SIGOUAM</h1><%-- Nombre del sistema --%>
        <small>Sistema de Gestión Operativa de Urgencias y Atención Médica</small><%-- Nombre completo del sistema --%>
    </div><%-- Fin del bloque de títulos --%>
    <div class="sesion-usuario"><%-- Bloque de la sesión --%>
        <span class="badge-header">Rol: <%= SigouamStore.escHtml(rolSesion.getEtiqueta()) %></span><%-- Muestra el rol del usuario --%>
        <form method="post" action="logout"><%-- Formulario para cerrar sesión --%>
            <button type="submit" class="btn-salir">Cerrar sesión</button><%-- Botón de cerrar sesión --%>
        </form><%-- Fin del formulario --%>
    </div><%-- Fin del bloque de la sesión --%>
</header><%-- Fin de la barra superior --%>

<%-- Barra de navegación entre módulos (solo las del rol) --%>
<div class="sub-bar"><%-- Barra secundaria --%>
    <nav class="tabs"><%-- Pestañas de navegación --%>
        <% if (Permisos.puedeVerVista(rol, "triage")) { %><%-- Si el rol puede ver triage --%>
        <a href="index.jsp?vista=triage" class="<%= "triage".equals(vista) ? "activo" : "" %>">Triage</a><%-- Pestaña de triage (resaltada si está activa) --%>
        <% } %><%-- Fin del if --%>
        <% if (Permisos.puedeVerVista(rol, "atender")) { %><%-- Si el rol puede ver atender --%>
        <a href="index.jsp?vista=atender" class="<%= "atender".equals(vista) ? "activo" : "" %>">Atender</a><%-- Pestaña de atender pacientes (para el doctor) --%>
        <% } %><%-- Fin del if --%>
        <% if (Permisos.puedeVerVista(rol, "consultorio")) { %><%-- Si el rol puede ver el consultorio --%>
        <a href="index.jsp?vista=consultorio" class="<%= "consultorio".equals(vista) ? "activo" : "" %>">Consultorio Médico</a><%-- Pestaña del consultorio --%>
        <% } %><%-- Fin del if --%>
        <% if (Permisos.puedeVerVista(rol, "historial")) { %><%-- Si el rol puede ver el historial --%>
        <a href="index.jsp?vista=historial" class="<%= "historial".equals(vista) ? "activo" : "" %>">Historial</a><%-- Pestaña del historial --%>
        <% } %><%-- Fin del if --%>
        <% if (Permisos.puedeVerVista(rol, "farmacia")) { %><%-- Si el rol puede ver farmacia --%>
        <a href="index.jsp?vista=farmacia" class="<%= "farmacia".equals(vista) ? "activo" : "" %>">Módulo Farmacia</a><%-- Pestaña de farmacia --%>
        <% } %><%-- Fin del if --%>
        <% if (Permisos.puedeVerVista(rol, "admin")) { %><%-- Si el rol puede ver administración --%>
        <a href="index.jsp?vista=admin" class="<%= "admin".equals(vista) ? "activo" : "" %>">Administración</a><%-- Pestaña de administración --%>
        <% } %><%-- Fin del if --%>
    </nav><%-- Fin de las pestañas --%>
    <div><%-- Bloque del contador --%>
        <span id="headerAtendidos">Atendidos hoy: <%= SigouamStore.atendidosDia(application) %></span><%-- Pacientes atendidos hoy --%>
    </div><%-- Fin del bloque del contador --%>
</div><%-- Fin de la barra secundaria --%>

<%-- Contenedor dinámico del módulo activo --%>
<div id="vistaContenido"><%-- Contenedor que cambia según la vista --%>
    <% if ("triage".equals(vista)) { %><%-- Si la vista es triage --%>
        <jsp:include page="Triage.jsp" /><%-- Incluye la página de triage --%>
    <% } else if ("atender".equals(vista)) { %><%-- Si la vista es atender --%>
        <jsp:include page="doctorAtender.jsp" /><%-- Incluye la página para llamar pacientes del doctor --%>
    <% } else if ("farmacia".equals(vista)) { %><%-- Si la vista es farmacia --%>
        <jsp:include page="Farmacia.jsp" /><%-- Incluye la página de farmacia --%>
    <% } else if ("admin".equals(vista)) { %><%-- Si la vista es administración --%>
        <jsp:include page="Administracion.jsp" /><%-- Incluye la página de administración --%>
    <% } else if ("historial".equals(vista)) { %><%-- Si la vista es historial --%>
        <jsp:include page="Historial.jsp" /><%-- Incluye la página del historial --%>
    <% } else { %><%-- En cualquier otro caso --%>
        <jsp:include page="Consultorio_Medico.jsp" /><%-- Incluye la página del consultorio --%>
    <% } %><%-- Fin del if --%>
</div><%-- Fin del contenedor --%>

<%-- Pie con estado de farmacia --%>
<footer class="footer-farmacia" id="footerFarmacia"><%-- Pie de página con el estado de farmacia --%>
    <div><%-- Bloque de texto --%>
        <strong>Estado de farmacia</strong><br><%-- Título del pie --%>
        <small id="footerPendientes"><%= recetasPendientes %> recetas pendientes de despacho</small><%-- Recetas pendientes de despacho --%>
    </div><%-- Fin del bloque de texto --%>
    <div><%-- Bloque de acciones --%>
        <span class="tag baja">● FARMACIA OPERATIVA</span><%-- Etiqueta de farmacia operativa --%>
        <% if (Permisos.puedeVerVista(rol, "farmacia")) { %><%-- Si el rol puede ver farmacia --%>
        <a href="index.jsp?vista=farmacia" class="btn-outline" style="text-decoration:none; padding:8px 14px;">Ver módulo de farmacia →</a><%-- Enlace al módulo de farmacia --%>
        <% } %><%-- Fin del if --%>
    </div><%-- Fin del bloque de acciones --%>
</footer><%-- Fin del pie de página --%>

<script src="js/sigouam.js"></script><%-- JavaScript del sistema --%>
</body><%-- Fin del cuerpo --%>
</html><%-- Fin del documento --%>
