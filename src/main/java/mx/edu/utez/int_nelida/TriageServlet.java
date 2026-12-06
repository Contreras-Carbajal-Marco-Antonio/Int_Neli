package mx.edu.utez.int_nelida; // Paquete principal de la aplicación

import jakarta.servlet.ServletException; // Excepción general de servlets
import jakarta.servlet.annotation.WebServlet; // Anotación para mapear el servlet a una URL
import jakarta.servlet.http.HttpServlet; // Clase base de los servlets HTTP
import jakarta.servlet.http.HttpServletRequest; // Petición que llega del navegador
import jakarta.servlet.http.HttpServletResponse; // Respuesta que se envía al navegador
import mx.edu.utez.int_nelida.Adicionales.ColaPrioridad; // Estructura cola con prioridad
import mx.edu.utez.int_nelida.Adicionales.Consulta; // Modelo de consulta
import mx.edu.utez.int_nelida.Adicionales.Paciente; // Modelo de paciente

import java.io.IOException; // Excepción de entrada/salida

@WebServlet(name = "TriageServlet", urlPatterns = "/triage") // Atiende las peticiones a /triage
public class TriageServlet extends HttpServlet { // Servlet que maneja la cola de triage

    @Override // Sobrescribe el método de HttpServlet
    protected void doPost(HttpServletRequest request, HttpServletResponse response) // Atiende peticiones POST
            throws ServletException, IOException { // Puede lanzar estas excepciones
        request.setCharacterEncoding("UTF-8"); // Lee los parámetros con acentos correctamente
        SigouamStore.inicializar(getServletContext()); // Asegura que las estructuras existan

        String accion = request.getParameter("accion"); // Lee la acción enviada por el formulario
        if (accion == null) accion = ""; // Evita null para el switch

        switch (accion) { // Decide qué hacer según la acción
            case "registrar": // Alta de paciente
                registrar(request); // Registra al paciente en la cola
                break; // Sale del switch
            case "actualizar": // Edición de paciente
                actualizar(request); // Actualiza sus datos
                break; // Sale del switch
            case "eliminar": // Baja de paciente
                eliminar(request); // Lo quita de la cola
                break; // Sale del switch
            case "llamar": // Llamar al siguiente paciente
                llamar(request); // Lo pasa a consultorio
                break; // Sale del switch
            default: // Acción desconocida
                break; // No hace nada
        }

        response.sendRedirect(request.getContextPath() + "/index.jsp?vista=triage"); // Regresa a la vista de triage
    }

    private void registrar(HttpServletRequest request) { // Agrega un paciente a la cola de triage
        String nombre = trim(request.getParameter("nombre")); // Lee nombre o CURP
        String genero = trim(request.getParameter("genero")); // Lee el género
        String motivo = trim(request.getParameter("motivo")); // Lee el motivo de visita
        int edad = parseInt(request.getParameter("edad"), 0); // Lee la edad (por defecto 0)
        int prioridad = parseInt(request.getParameter("prioridad"), 2); // Lee la prioridad (por defecto Media)

        if (nombre.isEmpty() || edad <= 0) return; // Valida nombre y edad

        int id = SigouamStore.nextId(getServletContext(), SigouamStore.SEQ_PACIENTE); // Genera id nuevo
        Paciente p = new Paciente(id, nombre, edad, genero, motivo, prioridad); // Crea el paciente
        SigouamStore.colaTriage(getServletContext()).agregar(p); // Lo inserta en la cola según prioridad
    }

    private void actualizar(HttpServletRequest request) { // Modifica los datos de un paciente en espera
        int id = parseInt(request.getParameter("id"), -1); // Lee el id (-1 si no es válido)
        if (id < 0) return; // Id inválido: no hace nada

        ColaPrioridad cola = SigouamStore.colaTriage(getServletContext()); // Obtiene la cola de triage
        Paciente existente = cola.buscarPorId(id); // Busca al paciente
        if (existente == null) return; // Si no existe, no hace nada

        String nombre = trim(request.getParameter("nombre")); // Lee el nuevo nombre
        String genero = trim(request.getParameter("genero")); // Lee el nuevo género
        String motivo = trim(request.getParameter("motivo")); // Lee el nuevo motivo
        int edad = parseInt(request.getParameter("edad"), existente.getEdad()); // Lee la edad (o conserva la actual)
        int prioridad = parseInt(request.getParameter("prioridad"), existente.getPrioridad()); // Lee la prioridad (o conserva la actual)

        existente.setNombre_o_curp(nombre.isEmpty() ? existente.getNombre_o_curp() : nombre); // Cambia el nombre si se envió
        existente.setGenero(genero.isEmpty() ? existente.getGenero() : genero); // Cambia el género si se envió
        existente.setMotivo(motivo.isEmpty() ? existente.getMotivo() : motivo); // Cambia el motivo si se envió
        existente.setEdad(edad); // Actualiza la edad
        existente.setPrioridad(prioridad); // Actualiza la prioridad
        cola.actualizar(existente); // Lo reacomoda en la cola según su nueva prioridad
    }

    private void eliminar(HttpServletRequest request) { // Quita un paciente de la cola
        int id = parseInt(request.getParameter("id"), -1); // Lee el id (-1 si no es válido)
        if (id < 0) return; // Id inválido: no hace nada
        SigouamStore.colaTriage(getServletContext()).eliminarPorId(id); // Elimina al paciente de la cola
    }

    private void llamar(HttpServletRequest request) { // Pasa al paciente más urgente a consultorio
        ColaPrioridad cola = SigouamStore.colaTriage(getServletContext()); // Obtiene la cola de triage
        if (cola.estaVacia()) return; // Si no hay pacientes, no hace nada

        String consultorio = trim(request.getParameter("consultorio")); // Lee el consultorio elegido
        if (consultorio.isEmpty()) consultorio = "Consultorio 02"; // Consultorio por defecto

        Paciente siguiente = cola.atender(); // Saca al paciente más urgente
        siguiente.setConsultorio(consultorio); // Le asigna el consultorio
        SigouamStore.setPacienteEnAtencion(getServletContext(), siguiente); // Lo marca como paciente en atención

        Consulta borrador = new Consulta( // Crea la consulta en borrador
                SigouamStore.nextId(getServletContext(), SigouamStore.SEQ_CONSULTA), // con un id nuevo
                siguiente); // para este paciente
        SigouamStore.setConsultaBorrador(getServletContext(), borrador); // Guarda el borrador
        SigouamStore.deshacer(getServletContext()).vaciar(); // Limpia acciones de la consulta anterior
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
