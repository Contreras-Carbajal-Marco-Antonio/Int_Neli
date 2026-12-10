package mx.edu.utez.int_nelida; // Paquete principal de la aplicación

import jakarta.servlet.ServletException; // Excepción general de servlets
import jakarta.servlet.annotation.WebServlet; // Anotación para mapear el servlet a una URL
import jakarta.servlet.http.HttpServlet; // Clase base de los servlets HTTP
import jakarta.servlet.http.HttpServletRequest; // Petición que llega del navegador
import jakarta.servlet.http.HttpServletResponse; // Respuesta que se envía al navegador
import mx.edu.utez.int_nelida.Adicionales.*; // Importa modelos y estructuras propias

import java.io.IOException; // Excepción de entrada/salida
import java.util.LinkedHashMap;
import java.util.Map;

@WebServlet(name = "FarmaciaServlet", urlPatterns = "/farmacia") // Atiende las peticiones a /farmacia
public class FarmaciaServlet extends HttpServlet { // Servlet que despacha recetas en farmacia

    @Override // Sobrescribe el método de HttpServlet
    protected void doPost(HttpServletRequest request, HttpServletResponse response) // Atiende peticiones POST
            throws ServletException, IOException { // Puede lanzar estas excepciones
        request.setCharacterEncoding("UTF-8"); // Lee los parámetros con acentos correctamente
        SigouamStore.inicializar(getServletContext()); // Asegura que las estructuras existan

        String accion = request.getParameter("accion"); // Lee la acción enviada por el formulario
        String error = null;
        String mensajeExito = "Receta despachada correctamente.";

        synchronized (SigouamStore.obtenerLock(getServletContext())) {
            if ("despachar".equals(accion)) {
                ResultadoDespacho res = despachar();
                error = res.error;
                if (res.mensaje != null) mensajeExito = res.mensaje;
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

        response.sendRedirect(request.getContextPath() + "/index.jsp?vista=farmacia"); // Regresa a la vista de farmacia
    }

    private ResultadoDespacho despachar() { // Atiende la receta al frente de la cola y descuenta inventario
        Cola<Receta> cola = SigouamStore.colaFarmacia(getServletContext()); // Obtiene la cola de recetas
        if (cola.estaVacia()) {
            return new ResultadoDespacho("No hay recetas pendientes para despachar.", null);
        }

        Receta siguiente = cola.consultarPrimero();
        Lista<AccionClinica> items = siguiente.getItems();

        // Verificar nuevamente las existencias antes de descontar inventario
        Map<String, Integer> totalesPorMed = new LinkedHashMap<>();
        for (int i = 0; i < items.tamanio(); i++) {
            AccionClinica item = items.obtener(i);
            String nombre = item.getDescripcion();
            totalesPorMed.put(nombre, totalesPorMed.getOrDefault(nombre, 0) + Math.max(1, item.getCantidad()));
        }

        for (Map.Entry<String, Integer> entry : totalesPorMed.entrySet()) {
            String nombreMed = entry.getKey();
            int requerido = entry.getValue();
            Medicamento med = SigouamStore.buscarMedicamentoPorNombre(getServletContext(), nombreMed);
            int disponible = (med == null) ? 0 : Math.max(0, med.getCantidad());
            if (med == null || requerido > disponible) {
                return new ResultadoDespacho(
                        "No hay suficientes existencias de " + nombreMed + " para despachar la receta. Disponibles: "
                                + disponible + (disponible == 1 ? " unidad." : " unidades."),
                        null
                );
            }
        }

        Receta receta = cola.atender(); // Saca la primera receta (FIFO)
        receta.setEstado("despachada"); // La marca como despachada

        // Descontar inventario
        for (int i = 0; i < items.tamanio(); i++) {
            AccionClinica item = items.obtener(i);
            Medicamento med = SigouamStore.buscarMedicamentoPorNombre(
                    getServletContext(), item.getDescripcion());
            if (med != null) {
                int nueva = med.getCantidad() - Math.max(1, item.getCantidad());
                med.setCantidad(Math.max(0, nueva));
            }
        }
        return new ResultadoDespacho(null, "Receta " + receta.getFolio() + " despachada correctamente.");
    }

    private static final class ResultadoDespacho {
        final String error;
        final String mensaje;

        ResultadoDespacho(String error, String mensaje) {
            this.error = error;
            this.mensaje = mensaje;
        }
    }
}
