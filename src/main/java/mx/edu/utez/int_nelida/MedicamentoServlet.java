package mx.edu.utez.int_nelida; // Paquete principal de la aplicación

import jakarta.servlet.ServletException; // Excepción general de servlets
import jakarta.servlet.annotation.WebServlet; // Anotación para mapear el servlet a una URL
import jakarta.servlet.http.HttpServlet; // Clase base de los servlets HTTP
import jakarta.servlet.http.HttpServletRequest; // Petición que llega del navegador
import jakarta.servlet.http.HttpServletResponse; // Respuesta que se envía al navegador
import mx.edu.utez.int_nelida.Adicionales.Lista; // Estructura lista enlazada
import mx.edu.utez.int_nelida.Adicionales.Medicamento; // Modelo de medicamento

import java.io.IOException; // Excepción de entrada/salida
import java.io.PrintWriter;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;

@WebServlet(name = "MedicamentoServlet", urlPatterns = "/medicamento") // Atiende las peticiones a /medicamento
public class MedicamentoServlet extends HttpServlet { // Servlet del CRUD de medicamentos

    @Override // Sobrescribe el método de HttpServlet
    protected void doPost(HttpServletRequest request, HttpServletResponse response) // Atiende peticiones POST
            throws ServletException, IOException { // Puede lanzar estas excepciones
        request.setCharacterEncoding("UTF-8"); // Lee los parámetros con acentos correctamente
        SigouamStore.inicializar(getServletContext()); // Asegura que las estructuras existan

        String accion = request.getParameter("accion"); // Lee la acción enviada por el formulario
        if (accion == null) accion = ""; // Evita null para el switch
                
        String error = null;

        switch (accion) { // Decide qué hacer según la acción
            case "crear": // Alta de medicamento
                error = crear(request); // Crea el medicamento
                break; // Sale del switch
            case "actualizar": // Edición de medicamento
                error = actualizar(request); // Actualiza el medicamento
                break; // Sale del switch
            case "eliminar": // Baja de medicamento
                eliminar(request); // Elimina el medicamento
                break; // Sale del switch
            default: // Acción desconocida
                error = "La acción solicitada no es válida.";
                break; // No hace nada
        }

        // Comprobar si la petición viene de Fetch API.
                boolean esAjax = "XMLHttpRequest".equals(
                        request.getHeader("X-Requested-With")
                );

        // Si es AJAX, responder con JSON.
                if (esAjax) {
                    response.setContentType("application/json");
                    response.setCharacterEncoding("UTF-8");

                    PrintWriter out = response.getWriter();

                    if (error != null) {
                        response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
                        out.print("{\"exito\":false,\"mensaje\":\"" + error + "\"}");
                    } else {
                        out.print("{\"exito\":true,\"mensaje\":\"Operación realizada correctamente.\"}");
                    }

                    out.flush();
                    return;
                }

        // Si no es AJAX, conservar el comportamiento anterior.
                if (error != null) {
                    request.getSession().setAttribute("errorMedicamento", error);
                }
                response.sendRedirect(
                        request.getContextPath() + "/index.jsp?vista=admin"
                );
    }

    private String crear(HttpServletRequest request) { // Agrega un medicamento al catálogo
        String nombre = trim(request.getParameter("nombre")); // Lee el nombre
        String categoria = trim(request.getParameter("categoria")); // Lee la categoría
        String caducidad = trim(request.getParameter("caducidad")); // Lee la caducidad
        String cantidadTexto = trim(request.getParameter("cantidad")); // Lee la cantidad

        String error = validarDatos(nombre, categoria, caducidad, cantidadTexto);

        if (error != null) return error;

        int cantidad = Integer.parseInt(cantidadTexto);

        int id = SigouamStore.nextId(
                getServletContext(), SigouamStore.SEQ_MEDICAMENTO
        );

        Medicamento m = new Medicamento(
                id, nombre, cantidad, categoria, caducidad
        );

        SigouamStore.medicamentos(getServletContext()).agregar(m);

        return null;
    }

    private String actualizar(HttpServletRequest request) { // Modifica un medicamento existente
        int id = parseInt(request.getParameter("id"), -1); // Lee el id (-1 si no es válido)
        int idx = SigouamStore.indiceMedicamento(getServletContext(), id); // Busca su posición con búsqueda binaria
        if (idx < 0) return "No se encontró el medicamento que deseas actualizar."; // Si no existe, no hace nada

        Lista<Medicamento> lista = SigouamStore.medicamentos(getServletContext()); // Obtiene el catálogo
        Medicamento m = lista.obtener(idx); // Obtiene el medicamento a editar

        String nombre = trim(request.getParameter("nombre")); // Lee el nuevo nombre
        String categoria = trim(request.getParameter("categoria")); // Lee la nueva categoría
        String caducidad = trim(request.getParameter("caducidad")); // Lee la nueva caducidad
        String cantidadTexto = trim(request.getParameter("cantidad")); // Lee la cantidad (o conserva la actual)

        String error = validarDatos(nombre, categoria, caducidad, cantidadTexto);

        if (error != null) return error;

        int cantidad = Integer.parseInt(cantidadTexto);

        m.setNombre(nombre);
        m.setCategoria(categoria);
        m.setCaducidad(caducidad);
        m.setCantidad(cantidad);

        lista.reemplazar(idx, m);

        return null;
    }

    private String validarDatos(String nombre, String categoria,
                                String caducidad, String cantidadTexto) {

        // Validar nombre.
        if (nombre.isEmpty()) {
            return "El nombre del medicamento es obligatorio.";
        }

        if (nombre.matches(".*\\d.*")) {
            return "El nombre del medicamento no debe contener números.";
        }

        // Validar categoría.
        if (categoria.isEmpty()) {
            return "La categoría del medicamento es obligatoria.";
        }

        if (categoria.matches(".*\\d.*")) {
            return "La categoría no debe contener números.";
        }

        // Validar fecha de caducidad.
        if (caducidad.isEmpty()) {
            return "La fecha de caducidad es obligatoria.";
        }

        try {
            LocalDate fecha = LocalDate.parse(caducidad);

            if (fecha.isBefore(LocalDate.now())) {
                return "La fecha de caducidad no puede ser anterior a la fecha actual.";
            }

        } catch (DateTimeParseException e) {
            return "La fecha de caducidad no tiene un formato válido.";
        }

        // Validar cantidad.
        if (cantidadTexto.isEmpty()) {
            return "La cantidad es obligatoria.";
        }

        try {
            int cantidad = Integer.parseInt(cantidadTexto);

            if (cantidad < 0) {
                return "La cantidad debe ser mayor o igual a 0.";
            }

        } catch (NumberFormatException e) {
            return "La cantidad debe ser un número entero mayor o igual a 0.";
        }

        return null;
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
