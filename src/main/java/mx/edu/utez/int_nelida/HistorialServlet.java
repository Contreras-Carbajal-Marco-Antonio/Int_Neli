package mx.edu.utez.int_nelida; // Paquete principal de la aplicación

import jakarta.servlet.ServletException; // Excepción general de servlets
import jakarta.servlet.annotation.WebServlet; // Anotación para mapear el servlet a una URL
import jakarta.servlet.http.HttpServlet; // Clase base de los servlets HTTP
import jakarta.servlet.http.HttpServletRequest; // Petición que llega del navegador
import jakarta.servlet.http.HttpServletResponse; // Respuesta que se envía al navegador
import mx.edu.utez.int_nelida.Adicionales.Consulta; // Modelo de consulta
import mx.edu.utez.int_nelida.Adicionales.Pila; // Estructura pila

import java.io.IOException; // Excepción de entrada/salida

@WebServlet(name = "HistorialServlet", urlPatterns = "/historial") // Atiende las peticiones a /historial
public class HistorialServlet extends HttpServlet { // Servlet que maneja el historial de consultas

    @Override // Sobrescribe el método de HttpServlet
    protected void doPost(HttpServletRequest request, HttpServletResponse response) // Atiende peticiones POST
            throws ServletException, IOException { // Puede lanzar estas excepciones
        request.setCharacterEncoding("UTF-8");
        SigouamStore.inicializar(getServletContext()); // Asegura que las estructuras existan
        String accion = request.getParameter("accion"); // Lee la acción enviada por el formulario
        Pila<Consulta> historial = SigouamStore.historial(getServletContext()); // Obtiene la pila de historial

        String error = null;
        String mensajeExito = "Consulta retirada del historial.";

        synchronized (SigouamStore.obtenerLock(getServletContext())) {
            if ("pop".equals(accion)) {
                if (historial.isEmpty()) {
                    error = "No hay consultas en el historial para retirar.";
                } else {
                    Consulta c = historial.pop();
                    request.getSession().setAttribute("consultaReevaluar", c);
                    mensajeExito = "Consulta #" + c.getId() + " retirada del historial.";
                }
            } else {
                error = "La acción solicitada no es válida.";
            }
        }

        if (SigouamStore.esAjax(request)) {
            if (error != null) {
                SigouamStore.responderJson(response, false, error);
            } else {
                SigouamStore.responderJson(response, true, mensajeExito);
            }
            return;
        }

        response.sendRedirect(request.getContextPath() + "/index.jsp?vista=historial"); // Regresa a la vista de historial
    }
}
