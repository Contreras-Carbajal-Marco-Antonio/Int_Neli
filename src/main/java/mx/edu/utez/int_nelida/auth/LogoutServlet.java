package mx.edu.utez.int_nelida.auth; // Paquete de las clases de inicio de sesión

import jakarta.servlet.annotation.WebServlet; // Anotación para mapear el servlet a una URL
import jakarta.servlet.http.HttpServlet; // Clase base de los servlets HTTP
import jakarta.servlet.http.HttpServletRequest; // Petición que llega del navegador
import jakarta.servlet.http.HttpServletResponse; // Respuesta que se envía al navegador
import jakarta.servlet.http.HttpSession; // Sesión del usuario

import java.io.IOException; // Excepción de entrada/salida

/** Cierra la sesión y regresa al login. */
@WebServlet(name = "LogoutServlet", urlPatterns = "/logout") // Atiende las peticiones a /logout
public class LogoutServlet extends HttpServlet { // Servlet que cierra la sesión

    @Override // Sobrescribe el método de HttpServlet
    protected void doPost(HttpServletRequest request, HttpServletResponse response) throws IOException { // Atiende el botón "Cerrar sesión" (POST)
        HttpSession sesion = request.getSession(false); // Obtiene la sesión actual sin crear una nueva
        if (sesion != null) sesion.invalidate(); // Si existe, la destruye
        response.sendRedirect(request.getContextPath() + "/login.jsp?salio=1"); // Regresa al login con el aviso de sesión cerrada
    }

    @Override // Sobrescribe el método de HttpServlet
    protected void doGet(HttpServletRequest request, HttpServletResponse response) throws IOException { // Si entran a /logout escribiendo la URL (GET)
        response.sendRedirect(request.getContextPath() + "/index.jsp"); // No cierra sesión: los manda al inicio
    }
}
