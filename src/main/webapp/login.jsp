<%@ page contentType="text/html;charset=UTF-8" language="java" %><%-- Página HTML en UTF-8 escrita con Java --%>
<%@ page import="mx.edu.utez.int_nelida.SigouamStore" %><%-- Importa utilidades del sistema (escHtml) --%>
<%@ page import="mx.edu.utez.int_nelida.auth.*" %><%-- Importa las clases del login (Rol, RolDao, Permisos) --%>
<%@ page import="java.util.*" %><%-- Importa List y Collections --%>
<%-- Inicio de sesión por rol --%>
<% // Bloque Java que prepara la página
    // Si ya hay sesión, no tiene caso mostrar el login
    if (session.getAttribute(Permisos.SESION_ROL) != null) { // Si ya hay un rol en la sesión
        response.sendRedirect(request.getContextPath() + "/index.jsp"); // Lo manda directo al sistema
        return; // Deja de procesar la página
    }

    String errorLogin = (String) session.getAttribute("errorLogin"); // Mensaje de error del último intento
    String rolElegido = (String) session.getAttribute("rolElegido"); // Rol que había elegido
    session.removeAttribute("errorLogin"); // Borra el mensaje para que no se repita
    session.removeAttribute("rolElegido"); // Borra el rol guardado
    boolean salio = "1".equals(request.getParameter("salio")); // true si viene de cerrar sesión

    List<Rol> roles = Collections.emptyList(); // Lista de roles (vacía por defecto)
    String errorBd = null; // Mensaje si falla la BD
    try { // Intenta leer los roles
        roles = RolDao.listarActivos(); // Lee los roles activos de MySQL
    } catch (Exception e) { // Si falla la conexión
        application.log("No se pudieron leer los roles", e); // Guarda el error en el log de Tomcat
        errorBd = "No se pudo conectar con la base de datos. Revisa que MySQL esté encendido y los datos de db.properties."; // Mensaje para el usuario
    }
%><%-- Fin del bloque Java --%>
<!DOCTYPE html><%-- Documento HTML5 --%>
<html lang="es"><%-- Página en español --%>
<head><%-- Encabezado del documento --%>
    <meta charset="UTF-8"><%-- Codificación de caracteres --%>
    <meta name="viewport" content="width=device-width, initial-scale=1"><%-- Se adapta a pantallas pequeñas --%>
    <title>SIGOUAM - Iniciar sesión</title><%-- Título de la pestaña --%>
    <link rel="stylesheet" href="Css/Style.css"><%-- Hoja de estilos del sistema --%>
</head><%-- Fin del encabezado --%>
<body><%-- Cuerpo de la página --%>

<header class="top-bar"><%-- Barra superior azul --%>
    <div><%-- Bloque de títulos --%>
        <h1>SIGOUAM</h1><%-- Nombre del sistema --%>
        <small>Sistema de Gestión Operativa de Urgencias y Atención Médica</small><%-- Nombre completo del sistema --%>
    </div><%-- Fin del bloque de títulos --%>
    <span class="badge-header">Hospital General - Urgencias</span><%-- Etiqueta del hospital --%>
</header><%-- Fin de la barra superior --%>

<main class="login-contenedor"><%-- Contenedor que centra la tarjeta --%>
    <section class="tarjeta login-tarjeta"><%-- Tarjeta del login --%>
        <h2>Iniciar sesión</h2><%-- Título de la tarjeta --%>
        <small>Elige tu rol y escribe la contraseña del área.</small><%-- Instrucción para el usuario --%>

        <% if (salio) { %><%-- Si viene de cerrar sesión --%>
            <div class="mensaje-exito" style="display:block; margin-top:15px;">Cerraste sesión correctamente.</div><%-- Aviso de sesión cerrada --%>
        <% } %><%-- Fin del if --%>
        <% if (errorLogin != null) { %><%-- Si hubo error en el login --%>
            <div class="mensaje-error" style="display:block; margin-top:15px;"><%= SigouamStore.escHtml(errorLogin) %></div><%-- Muestra el error escapado --%>
        <% } %><%-- Fin del if --%>
        <% if (errorBd != null) { %><%-- Si falló la base de datos --%>
            <div class="mensaje-error" style="display:block; margin-top:15px;"><%= SigouamStore.escHtml(errorBd) %></div><%-- Muestra el error de la BD --%>
        <% } %><%-- Fin del if --%>

        <form method="post" action="login" class="login-form"><%-- Formulario que envía los datos a /login --%>
            <label for="selectRol"><strong>Rol</strong></label><%-- Etiqueta de la lista de roles --%>
            <select name="rol" id="selectRol" required><%-- Lista de roles --%>
                <option value="">Selecciona tu rol</option><%-- Opción vacía por defecto --%>
                <% for (Rol r : roles) { %><%-- Recorre los roles de la BD --%>
                    <option value="<%= SigouamStore.escHtml(r.getNombre()) %>"<%-- Valor que se envía: nombre del rol --%>
                            <%= r.getNombre().equals(rolElegido) ? "selected" : "" %>><%-- Deja seleccionado el rol del intento anterior --%>
                        <%= SigouamStore.escHtml(r.getEtiqueta()) %> · <%= SigouamStore.escHtml(r.getDescripcion()) %><%-- Texto visible: rol y descripción --%>
                    </option><%-- Fin de la opción --%>
                <% } %><%-- Fin del for --%>
            </select><%-- Fin de la lista --%>

            <label for="inputContrasena"><strong>Contraseña</strong></label><%-- Etiqueta de la contraseña --%>
            <input type="password" name="contrasena" id="inputContrasena" required autocomplete="current-password"><%-- Campo de contraseña (oculta lo escrito) --%>

            <button type="submit" class="btn-azul login-boton">Entrar</button><%-- Botón para entrar --%>
        </form><%-- Fin del formulario --%>
    </section><%-- Fin de la tarjeta --%>
</main><%-- Fin del contenedor --%>

</body><%-- Fin del cuerpo --%>
</html><%-- Fin del documento --%>
