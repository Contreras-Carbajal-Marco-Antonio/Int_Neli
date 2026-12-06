package mx.edu.utez.int_nelida; // Paquete principal de la aplicación

import jakarta.servlet.ServletException; // Excepción general de servlets
import jakarta.servlet.annotation.WebServlet; // Anotación para mapear el servlet a una URL
import jakarta.servlet.http.HttpServlet; // Clase base de los servlets HTTP
import jakarta.servlet.http.HttpServletRequest; // Petición que llega del navegador
import jakarta.servlet.http.HttpServletResponse; // Respuesta que se envía al navegador
import mx.edu.utez.int_nelida.Adicionales.Lista; // Estructura lista enlazada
import mx.edu.utez.int_nelida.Adicionales.Medicamento; // Modelo de medicamento

import java.io.IOException; // Excepción de entrada/salida

@WebServlet(name = "MedicamentoServlet", urlPatterns = "/medicamento") // Atiende las peticiones a /medicamento
public class MedicamentoServlet extends HttpServlet { // Servlet del CRUD de medicamentos

    @Override // Sobrescribe el método de HttpServlet
    protected void doPost(HttpServletRequest request, HttpServletResponse response) // Atiende peticiones POST
            throws ServletException, IOException { // Puede lanzar estas excepciones
        request.setCharacterEncoding("UTF-8"); // Lee los parámetros con acentos correctamente
        SigouamStore.inicializar(getServletContext()); // Asegura que las estructuras existan

        String accion = request.getParameter("accion"); // Lee la acción enviada por el formulario
        if (accion == null) accion = ""; // Evita null para el switch

        switch (accion) { // Decide qué hacer según la acción
            case "crear": // Alta de medicamento
                crear(request); // Crea el medicamento
                break; // Sale del switch
            case "actualizar": // Edición de medicamento
                actualizar(request); // Actualiza el medicamento
                break; // Sale del switch
            case "eliminar": // Baja de medicamento
                eliminar(request); // Elimina el medicamento
                break; // Sale del switch
            default: // Acción desconocida
                break; // No hace nada
        }

        response.sendRedirect(request.getContextPath() + "/index.jsp?vista=admin"); // Regresa a la vista de administración
    }

    private void crear(HttpServletRequest request) { // Agrega un medicamento al catálogo
        String nombre = trim(request.getParameter("nombre")); // Lee el nombre
        String categoria = trim(request.getParameter("categoria")); // Lee la categoría
        String caducidad = trim(request.getParameter("caducidad")); // Lee la caducidad
        int cantidad = parseInt(request.getParameter("cantidad"), 0); // Lee la cantidad (por defecto 0)

        if (nombre.isEmpty()) return; // Sin nombre no se crea

        int id = SigouamStore.nextId(getServletContext(), SigouamStore.SEQ_MEDICAMENTO); // Genera id nuevo
        Medicamento m = new Medicamento(id, nombre, cantidad, categoria, caducidad); // Crea el medicamento
        SigouamStore.medicamentos(getServletContext()).agregar(m); // Lo agrega al catálogo
    }

    private void actualizar(HttpServletRequest request) { // Modifica un medicamento existente
        int id = parseInt(request.getParameter("id"), -1); // Lee el id (-1 si no es válido)
        int idx = SigouamStore.indiceMedicamento(getServletContext(), id); // Busca su posición con búsqueda binaria
        if (idx < 0) return; // Si no existe, no hace nada

        Lista<Medicamento> lista = SigouamStore.medicamentos(getServletContext()); // Obtiene el catálogo
        Medicamento m = lista.obtener(idx); // Obtiene el medicamento a editar

        String nombre = trim(request.getParameter("nombre")); // Lee el nuevo nombre
        String categoria = trim(request.getParameter("categoria")); // Lee la nueva categoría
        String caducidad = trim(request.getParameter("caducidad")); // Lee la nueva caducidad
        int cantidad = parseInt(request.getParameter("cantidad"), m.getCantidad()); // Lee la cantidad (o conserva la actual)

        if (!nombre.isEmpty()) m.setNombre(nombre); // Cambia el nombre si se envió
        if (!categoria.isEmpty()) m.setCategoria(categoria); // Cambia la categoría si se envió
        if (!caducidad.isEmpty()) m.setCaducidad(caducidad); // Cambia la caducidad si se envió
        m.setCantidad(cantidad); // Actualiza la cantidad
        lista.reemplazar(idx, m); // Guarda el medicamento actualizado en la lista
    }

    private void eliminar(HttpServletRequest request) { // Elimina un medicamento del catálogo
        int id = parseInt(request.getParameter("id"), -1); // Lee el id (-1 si no es válido)
        int idx = SigouamStore.indiceMedicamento(getServletContext(), id); // Busca su posición
        if (idx >= 0) { // Si existe
            SigouamStore.medicamentos(getServletContext()).eliminarEn(idx); // Lo elimina de la lista
        }
    }

    private static String trim(String v) { // Limpia un texto evitando null
        return v == null ? "" : v.trim(); // Null se vuelve "", si no se recortan espacios
    }

    private static int parseInt(String v, int def) { // Convierte texto a entero con valor por defecto
        try { // Intenta convertir
            return Integer.parseInt(v); // Devuelve el número
        } catch (Exception e) { // Si el texto no es un número válido
            return def; // Devuelve el valor por defecto
        }
    }
}
