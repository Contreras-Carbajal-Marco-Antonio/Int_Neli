package mx.edu.utez.int_nelida; // Paquete principal de la aplicación

import jakarta.servlet.ServletException; // Excepción general de servlets
import jakarta.servlet.annotation.WebServlet; // Anotación para mapear el servlet a una URL
import jakarta.servlet.http.HttpServlet; // Clase base de los servlets HTTP
import jakarta.servlet.http.HttpServletRequest; // Petición que llega del navegador
import jakarta.servlet.http.HttpServletResponse; // Respuesta que se envía al navegador
import mx.edu.utez.int_nelida.Adicionales.*; // Importa modelos y estructuras propias

import java.io.IOException; // Excepción de entrada/salida

@WebServlet(name = "FarmaciaServlet", urlPatterns = "/farmacia") // Atiende las peticiones a /farmacia
public class FarmaciaServlet extends HttpServlet { // Servlet que despacha recetas en farmacia

    @Override // Sobrescribe el método de HttpServlet
    protected void doPost(HttpServletRequest request, HttpServletResponse response) // Atiende peticiones POST
            throws ServletException, IOException { // Puede lanzar estas excepciones
        request.setCharacterEncoding("UTF-8"); // Lee los parámetros con acentos correctamente
        SigouamStore.inicializar(getServletContext()); // Asegura que las estructuras existan

        String accion = request.getParameter("accion"); // Lee la acción enviada por el formulario
        if ("despachar".equals(accion)) { // Si se pidió despachar
            despachar(); // Despacha la siguiente receta
        }

        response.sendRedirect(request.getContextPath() + "/index.jsp?vista=farmacia"); // Regresa a la vista de farmacia
    }

    private void despachar() { // Atiende la receta al frente de la cola y descuenta inventario
        Cola<Receta> cola = SigouamStore.colaFarmacia(getServletContext()); // Obtiene la cola de recetas
        if (cola.estaVacia()) return; // Si no hay recetas, no hace nada

        Receta receta = cola.atender(); // Saca la primera receta (FIFO)
        receta.setEstado("despachada"); // La marca como despachada

        // Descontar inventario
        Lista<AccionClinica> items = receta.getItems(); // Medicamentos de la receta
        for (int i = 0; i < items.tamanio(); i++) { // Recorre cada medicamento recetado
            AccionClinica item = items.obtener(i); // Medicamento actual de la receta
            Medicamento med = SigouamStore.buscarMedicamentoPorNombre( // Busca ese medicamento en el catálogo
                    getServletContext(), item.getDescripcion()); // usando su nombre
            if (med != null) { // Si existe en el catálogo
                int nueva = med.getCantidad() - Math.max(1, item.getCantidad()); // Resta lo recetado (mínimo 1)
                med.setCantidad(Math.max(0, nueva)); // Actualiza sin bajar de 0
            }
        }
    }
}
