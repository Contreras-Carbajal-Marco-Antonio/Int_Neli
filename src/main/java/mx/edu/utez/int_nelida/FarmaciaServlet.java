package mx.edu.utez.int_nelida; // Paquete principal de la aplicación

import jakarta.servlet.ServletException; // Excepción general de servlets
import jakarta.servlet.annotation.WebServlet; // Anotación para mapear el servlet a una URL
import jakarta.servlet.http.HttpServlet; // Clase base de los servlets HTTP
import jakarta.servlet.http.HttpServletRequest; // Petición que llega del navegador
import jakarta.servlet.http.HttpServletResponse; // Respuesta que se envía al navegador
import mx.edu.utez.int_nelida.Adicionales.*; // Importa modelos y estructuras propias
import mx.edu.utez.int_nelida.bd.BdException; // Error al leer de la BD
import mx.edu.utez.int_nelida.bd.RecetaDao; // Recetas en la BD

import java.io.IOException; // Excepción de entrada/salida
import java.sql.SQLException; // Error de base de datos
import java.util.LinkedHashMap; // Mapa que respeta el orden de inserción
import java.util.Map; // Interfaz de mapa (llave -> valor)

@WebServlet(name = "FarmaciaServlet", urlPatterns = "/farmacia") // Atiende las peticiones a /farmacia
public class FarmaciaServlet extends HttpServlet { // Servlet que despacha recetas en farmacia

    @Override // Sobrescribe el método de HttpServlet
    protected void doPost(HttpServletRequest request, HttpServletResponse response) // Atiende peticiones POST
            throws ServletException, IOException { // Puede lanzar estas excepciones
        request.setCharacterEncoding("UTF-8"); // Lee los parámetros con acentos correctamente
        SigouamStore.inicializar(getServletContext()); // Asegura que las estructuras existan

        String accion = request.getParameter("accion"); // Lee la acción enviada por el formulario
        String error = null; // Mensaje de error (null si todo sale bien)
        String mensajeExito = "Receta despachada correctamente."; // Mensaje que se muestra si sale bien

        synchronized (SigouamStore.obtenerLock(getServletContext())) { // Bloquea el sistema para que dos peticiones no choquen
            try { // La acción lee y guarda en la BD
                if ("despachar".equals(accion)) { // Si se pidió despachar
                    ResultadoDespacho res = despachar(); // Intenta despachar la siguiente receta
                    error = res.error; // Guarda el error (si hubo)
                    if (res.mensaje != null) mensajeExito = res.mensaje; // Si hay mensaje de éxito lo usa
                } else { // Si la acción no es despachar
                    error = "La acción solicitada no es válida."; // Mensaje de acción inválida
                }
            } catch (SQLException | BdException e) { // Si la BD falló
                log("Error de base de datos en farmacia", e); // Guarda el detalle en el log de Tomcat
                error = "No se pudo guardar en la base de datos. Inténtalo de nuevo."; // Mensaje para el usuario
            } finally { // Siempre
                SigouamStore.invalidar(); // Lo siguiente que se lea vendrá fresco de la BD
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

        response.sendRedirect(request.getContextPath() + "/index.jsp?vista=farmacia"); // Regresa a la vista de farmacia
    }

    private ResultadoDespacho despachar() throws SQLException { // Atiende la receta al frente de la cola y descuenta inventario
        Cola<Receta> cola = SigouamStore.colaFarmacia(getServletContext()); // Obtiene la cola de recetas
        if (cola.estaVacia()) { // Si no hay recetas en la cola
            return new ResultadoDespacho("No hay recetas pendientes para despachar.", null); // Devuelve el error de cola vacía
        }

        Receta siguiente = cola.consultarPrimero(); // Mira la receta al frente sin sacarla
        Lista<AccionClinica> items = siguiente.getItems(); // Medicamentos de la receta

        // Verificar nuevamente las existencias antes de descontar inventario
        Map<String, Integer> totalesPorMed = new LinkedHashMap<>(); // Total pedido de cada medicamento
        for (int i = 0; i < items.tamanio(); i++) { // Recorre los medicamentos de la receta
            AccionClinica item = items.obtener(i); // Medicamento actual
            String nombre = item.getDescripcion(); // Nombre del medicamento
            totalesPorMed.put(nombre, totalesPorMed.getOrDefault(nombre, 0) + Math.max(1, item.getCantidad())); // Suma la cantidad pedida (mínimo 1)
        }

        Map<Integer, Integer> descontarPorId = new LinkedHashMap<>(); // id de medicamento -> unidades a descontar
        Map<Integer, String> nombrePorId = new LinkedHashMap<>(); // id de medicamento -> nombre (para los mensajes)
        for (Map.Entry<String, Integer> entry : totalesPorMed.entrySet()) { // Revisa cada medicamento de la receta
            String nombreMed = entry.getKey(); // Nombre del medicamento
            int requerido = entry.getValue(); // Cantidad total requerida
            Medicamento med = SigouamStore.buscarMedicamentoPorNombre(getServletContext(), nombreMed); // Lo busca en el catálogo
            int disponible = (med == null) ? 0 : Math.max(0, med.getCantidad()); // Existencias disponibles (0 si no existe)
            if (med == null || requerido > disponible) { // Si no existe o no alcanza
                return new ResultadoDespacho( // Devuelve el error de existencias
                        "No hay suficientes existencias de " + nombreMed + " para despachar la receta. Disponibles: " // Mensaje con el medicamento que falta
                                + disponible + (disponible == 1 ? " unidad." : " unidades."), // Unidades disponibles en singular o plural
                        null // Sin mensaje de éxito
                );
            }
            descontarPorId.merge(med.getId(), requerido, Integer::sum); // Lo que se va a descontar de este medicamento
            nombrePorId.put(med.getId(), med.getNombre()); // Su nombre
        }

        // En la BD, todo junto: marca la receta como despachada y descuenta el inventario
        String errorBd = RecetaDao.despachar(siguiente, descontarPorId, nombrePorId); // Una sola transacción
        if (errorBd != null) { // Si otra computadora se adelantó o ya no alcanzan las existencias
            return new ResultadoDespacho(errorBd, null); // Devuelve el error (no se cambió nada)
        }
        Receta receta = cola.atender(); // Saca la primera receta de la cola (FIFO)
        return new ResultadoDespacho(null, "Receta " + receta.getFolio() + " despachada correctamente."); // Devuelve el mensaje de éxito con el folio
    }

    private static final class ResultadoDespacho { // Resultado de despachar: error o mensaje
        final String error; // Error (null si salió bien)
        final String mensaje; // Mensaje de éxito

        ResultadoDespacho(String error, String mensaje) { // Constructor del resultado
            this.error = error; // Guarda el error
            this.mensaje = mensaje; // Guarda el mensaje
        }
    }
}
