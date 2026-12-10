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
        request.setCharacterEncoding("UTF-8"); // Lee los parámetros con acentos correctamente
        SigouamStore.inicializar(getServletContext()); // Asegura que las estructuras existan
        String accion = request.getParameter("accion"); // Lee la acción enviada por el formulario
        Pila<Consulta> historial = SigouamStore.historial(getServletContext()); // Obtiene la pila de historial

        String error = null; // Mensaje de error (null si todo sale bien)
        String mensajeExito = "Consulta retirada del historial."; // Mensaje que se muestra si sale bien

        synchronized (SigouamStore.obtenerLock(getServletContext())) { // Bloquea el sistema para que dos peticiones no choquen
            if ("pop".equals(accion)) { // Si se pidió sacar la última consulta
                if (historial.isEmpty()) { // Si el historial está vacío
                    error = "No hay consultas en el historial para retirar."; // Mensaje de historial vacío
                } else { // Si hay consultas
                    Consulta c = historial.pop(); // Saca la consulta más reciente de la pila
                    request.getSession().setAttribute("consultaReevaluar", c); // La guarda en la sesión para revalorarla
                    mensajeExito = "Consulta #" + c.getId() + " retirada del historial."; // Mensaje con el número de consulta
                }
            } else { // Si la acción no es pop
                error = "La acción solicitada no es válida."; // Mensaje de acción inválida
            }
        }

        if (SigouamStore.esAjax(request)) { // Si la petición vino por AJAX
            if (error != null) { // Si hubo error
                SigouamStore.responderJson(response, false, error); // Responde JSON con el error (400)
            } else { // Si salió bien
                SigouamStore.responderJson(response, true, mensajeExito); // Responde JSON con el mensaje de éxito
            }
            return; // Termina sin redirigir
        }

        response.sendRedirect(request.getContextPath() + "/index.jsp?vista=historial"); // Regresa a la vista de historial
    }
}
