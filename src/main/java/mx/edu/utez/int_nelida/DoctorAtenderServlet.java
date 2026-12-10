package mx.edu.utez.int_nelida; // Paquete principal de la aplicación

import jakarta.servlet.ServletException; // Excepción general de servlets
import jakarta.servlet.annotation.WebServlet; // Anotación para mapear el servlet a una URL
import jakarta.servlet.http.HttpServlet; // Clase base de los servlets HTTP
import jakarta.servlet.http.HttpServletRequest; // Petición que llega del navegador
import jakarta.servlet.http.HttpServletResponse; // Respuesta que se envía al navegador

import mx.edu.utez.int_nelida.bd.BdException; // Error al leer de la BD

import java.io.IOException; // Excepción de entrada/salida
import java.sql.SQLException; // Error de base de datos

/**
 * Atiende las peticiones de la vista "Atender" del doctor:
 * solo permite llamar al siguiente paciente en espera (si no hay uno en revisión).
 */
@WebServlet(name = "DoctorAtenderServlet", urlPatterns = "/atender") // Atiende las peticiones a /atender
public class DoctorAtenderServlet extends HttpServlet { // Servlet para que el doctor llame a atender pacientes

    @Override // Sobrescribe el método de HttpServlet
    protected void doPost(HttpServletRequest request, HttpServletResponse response) // Atiende peticiones POST
            throws ServletException, IOException { // Puede lanzar estas excepciones
        request.setCharacterEncoding("UTF-8"); // Lee los parámetros con acentos correctamente
        SigouamStore.inicializar(getServletContext()); // Asegura que las estructuras existan

        String accion = request.getParameter("accion"); // Lee la acción enviada por el formulario
        accion = accion == null ? "" : accion.trim(); // Quita espacios si viene el parámetro

        String error = null; // Mensaje de error (null si todo sale bien)
        int errorStatus = HttpServletResponse.SC_BAD_REQUEST; // Código HTTP del error (400 por defecto)
        String mensajeExito = null; // Mensaje que se muestra si sale bien

        synchronized (SigouamStore.obtenerLock(getServletContext())) { // Bloquea el sistema para que dos peticiones no choquen
          try { // Llamar lee y guarda en la BD
              if ("llamar".equals(accion)) { // Solo permite llamar al siguiente paciente
                  SigouamStore.ResultadoLlamado res = SigouamStore.llamarSiguientePaciente( // Llama al siguiente si no hay nadie en revisión
                          getServletContext(), request.getParameter("consultorio"));
                  error = res.error; // Guarda el error (si hubo)
                  if (res.esConflicto) { // Si ya había un paciente en revisión
                      errorStatus = HttpServletResponse.SC_CONFLICT; // Usa el código 409 (conflicto)
                  }
                  mensajeExito = res.mensaje; // Mensaje de éxito
              } else { // Cualquier otra acción (ej. registrar/editar/eliminar) no está permitida aquí
                  error = "La acción solicitada no es válida."; // Mensaje de acción inválida
              }
          } catch (SQLException | BdException e) { // Si la BD falló
            log("Error de base de datos al llamar paciente", e); // Guarda el detalle en el log de Tomcat
            error = "No se pudo guardar en la base de datos. Inténtalo de nuevo."; // Mensaje para el usuario
            errorStatus = HttpServletResponse.SC_INTERNAL_SERVER_ERROR; // Código 500
          } finally { // Siempre
            SigouamStore.invalidar(); // Lo siguiente que se lea vendrá fresco de la BD
          }
        }

        if (SigouamStore.esAjax(request)) { // Si la petición vino por AJAX
            if (error != null) { // Si hubo error
                SigouamStore.responderJson(response, errorStatus, false, error); // Responde JSON con el error y su código
            } else { // Si salió bien
                SigouamStore.responderJson(response, HttpServletResponse.SC_OK, true, mensajeExito); // Responde JSON con el mensaje de éxito
            }
            return; // Termina sin redirigir
        }

        if (error != null) { // Si hubo error (flujo sin AJAX)
            request.getSession().setAttribute("errorAtender", error); // Lo guarda en la sesión
        } else { // Si salió bien
            request.getSession().setAttribute("exitoAtender", mensajeExito); // Guarda el aviso de éxito en la sesión
        }
        response.sendRedirect(request.getContextPath() + "/index.jsp?vista=atender"); // Regresa a la vista de atender
    }
}
