<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ page import="mx.edu.utez.int_nelida.SigouamStore" %>
<%@ page import="mx.edu.utez.int_nelida.Adicionales.*" %>
<%-- Inicialización de vista principal --%>
<%
    SigouamStore.inicializar(application);
    String vista = request.getParameter("vista");
    if (vista == null || vista.isEmpty()) {
        vista = "triage";
    }
    Cola<Receta> colaFarm = SigouamStore.colaFarmacia(application);
    int recetasPendientes = colaFarm.tamanio();
%>
<!DOCTYPE html>
<html lang="es">
<head>
    <meta charset="UTF-8">
    <title>SIGOUAM - Sistema Hospitalario</title>
    <link rel="stylesheet" href="Css/Style.css">
</head>
<body>

<%-- Barra superior --%>
<header class="top-bar">
    <div>
        <h1>SIGOUAM</h1>
        <small>Sistema de Gestión Operativa de Urgencias y Atención Médica</small>
    </div>
    <span class="badge-header">Hospital General - Urgencias</span>
</header>

<%-- Barra de navegación entre módulos --%>
<div class="sub-bar">
    <nav class="tabs">
        <a href="index.jsp?vista=triage" class="<%= "triage".equals(vista) ? "activo" : "" %>">Triage</a>
        <a href="index.jsp?vista=consultorio" class="<%= "consultorio".equals(vista) ? "activo" : "" %>">Consultorio Médico</a>
        <a href="index.jsp?vista=historial" class="<%= "historial".equals(vista) ? "activo" : "" %>">Historial</a>
        <a href="index.jsp?vista=farmacia" class="<%= "farmacia".equals(vista) ? "activo" : "" %>">Módulo Farmacia</a>
        <a href="index.jsp?vista=admin" class="<%= "admin".equals(vista) ? "activo" : "" %>">Administración</a>
    </nav>
    <div>
        <span id="headerAtendidos">Atendidos hoy: <%= SigouamStore.atendidosDia(application) %></span>
    </div>
</div>

<%-- Contenedor dinámico del módulo activo --%>
<div id="vistaContenido">
    <% if ("triage".equals(vista)) { %>
        <jsp:include page="Triage.jsp" />
    <% } else if ("farmacia".equals(vista)) { %>
        <jsp:include page="Farmacia.jsp" />
    <% } else if ("admin".equals(vista)) { %>
        <jsp:include page="Administracion.jsp" />
    <% } else if ("historial".equals(vista)) { %>
        <jsp:include page="Historial.jsp" />
    <% } else { %>
        <jsp:include page="Consultorio_Medico.jsp" />
    <% } %>
</div>

<%-- Pie con estado de farmacia --%>
<footer class="footer-farmacia" id="footerFarmacia">
    <div>
        <strong>Estado de farmacia</strong><br>
        <small id="footerPendientes"><%= recetasPendientes %> recetas pendientes de despacho</small>
    </div>
    <div>
        <span class="tag baja">● FARMACIA OPERATIVA</span>
        <a href="index.jsp?vista=farmacia" class="btn-outline" style="text-decoration:none; padding:8px 14px;">Ver módulo de farmacia →</a>
    </div>
</footer>

<script src="js/sigouam.js"></script>
</body>
</html>
