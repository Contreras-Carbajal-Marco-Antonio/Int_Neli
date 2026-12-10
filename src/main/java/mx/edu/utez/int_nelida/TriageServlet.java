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
import java.util.regex.Pattern;

@WebServlet(name = "TriageServlet", urlPatterns = "/triage") // Atiende las peticiones a /triage
public class TriageServlet extends HttpServlet { // Servlet que maneja la cola de triage

    public static final int EDAD_MINIMA = 1;
    public static final int EDAD_MAXIMA = 120;
    public static final int NOMBRE_MAX_LONGITUD = 120;

    private static final Pattern PATRON_NOMBRE = Pattern.compile("^[\\p{L}]+(?:(?:\\s+|-)[\\p{L}]+)*$");
    private static final Pattern PATRON_ENTERO = Pattern.compile("^-?\\d+$");

    @Override // Sobrescribe el método de HttpServlet
    protected void doPost(HttpServletRequest request, HttpServletResponse response) // Atiende peticiones POST
            throws ServletException, IOException { // Puede lanzar estas excepciones
        request.setCharacterEncoding("UTF-8"); // Lee los parámetros con acentos correctamente
        SigouamStore.inicializar(getServletContext()); // Asegura que las estructuras existan

        String accion = trim(request.getParameter("accion")); // Lee la acción enviada por el formulario
        String error = null;
        int errorStatus = HttpServletResponse.SC_BAD_REQUEST;
        String mensajeExito = "Operación realizada correctamente.";

        synchronized (SigouamStore.obtenerLock(getServletContext())) {
            switch (accion) { // Decide qué hacer según la acción
                case "registrar": // Alta de paciente
                    error = registrar(request);
                    mensajeExito = "Paciente registrado en la cola de triage.";
                    break;
                case "actualizar": // Edición de paciente
                    error = actualizar(request);
                    mensajeExito = "Datos del paciente actualizados.";
                    break;
                case "eliminar": // Baja de paciente
                    error = eliminar(request);
                    mensajeExito = "Paciente eliminado de la cola.";
                    break;
                case "llamar": // Llamar al siguiente paciente
                    ResultadoLlamado res = llamar(request);
                    error = res.error;
                    if (res.esConflicto) {
                        errorStatus = HttpServletResponse.SC_CONFLICT;
                    }
                    mensajeExito = res.mensaje;
                    break;
                default: // Acción desconocida
                    error = "La acción solicitada no es válida.";
                    break;
            }
        }

        if (SigouamStore.esAjax(request)) {
            if (error != null) {
                SigouamStore.responderJson(response, errorStatus, false, error);
            } else {
                SigouamStore.responderJson(response, HttpServletResponse.SC_OK, true, mensajeExito);
            }
            return;
        }

        if (error != null) {
            String attr = "llamar".equals(accion) ? "errorLlamarTriage" : "errorTriage";
            request.getSession().setAttribute(attr, error);
        }
        response.sendRedirect(request.getContextPath() + "/index.jsp?vista=triage"); // Regresa a la vista de triage
    }

    private String registrar(HttpServletRequest request) { // Agrega un paciente a la cola de triage
        String nombre = trim(request.getParameter("nombre"));
        String genero = trim(request.getParameter("genero"));
        String motivo = trim(request.getParameter("motivo"));
        String edadTexto = trim(request.getParameter("edad"));
        int prioridad = parseInt(request.getParameter("prioridad"), 2);

        String errNombre = validarNombre(nombre);
        if (errNombre != null) return errNombre;

        String errEdad = validarEdad(edadTexto);
        if (errEdad != null) return errEdad;
        int edad = Integer.parseInt(edadTexto);

        if (genero.isEmpty()) return "El género es obligatorio.";
        if (motivo.isEmpty()) return "El motivo de consulta es obligatorio.";
        if (prioridad < 1 || prioridad > 3) prioridad = 2;

        int id = SigouamStore.nextId(getServletContext(), SigouamStore.SEQ_PACIENTE);
        Paciente p = new Paciente(id, nombre, edad, genero, motivo, prioridad);
        SigouamStore.colaTriage(getServletContext()).agregar(p);
        return null;
    }

    private String actualizar(HttpServletRequest request) { // Modifica los datos de un paciente en espera
        int id = parseInt(request.getParameter("id"), -1);
        if (id < 0) return "Identificador de paciente no válido.";

        ColaPrioridad cola = SigouamStore.colaTriage(getServletContext());
        Paciente existente = cola.buscarPorId(id);
        if (existente == null) return "No se encontró el paciente que deseas actualizar.";

        String nombre = trim(request.getParameter("nombre"));
        String genero = trim(request.getParameter("genero"));
        String motivo = trim(request.getParameter("motivo"));
        String edadTexto = trim(request.getParameter("edad"));
        int prioridad = parseInt(request.getParameter("prioridad"), existente.getPrioridad());

        String errNombre = validarNombre(nombre);
        if (errNombre != null) return errNombre;

        String errEdad = validarEdad(edadTexto);
        if (errEdad != null) return errEdad;
        int edad = Integer.parseInt(edadTexto);

        if (genero.isEmpty()) return "El género es obligatorio.";
        if (motivo.isEmpty()) return "El motivo de consulta es obligatorio.";
        if (prioridad < 1 || prioridad > 3) prioridad = existente.getPrioridad();

        existente.setNombre_o_curp(nombre);
        existente.setGenero(genero);
        existente.setMotivo(motivo);
        existente.setEdad(edad);
        existente.setPrioridad(prioridad);
        cola.actualizar(existente);
        return null;
    }

    private String eliminar(HttpServletRequest request) { // Quita un paciente de la cola
        int id = parseInt(request.getParameter("id"), -1);
        if (id < 0) return "Identificador de paciente no válido.";
        boolean eliminado = SigouamStore.colaTriage(getServletContext()).eliminarPorId(id);
        return eliminado ? null : "El paciente ya no se encuentra en la cola.";
    }

    private ResultadoLlamado llamar(HttpServletRequest request) { // Pasa al paciente más urgente a consultorio
        Paciente actualEnAtencion = SigouamStore.pacienteEnAtencion(getServletContext());
        if (actualEnAtencion != null) {
            return ResultadoLlamado.conflicto(
                    "Ya hay un paciente en atención en el consultorio médico. Debes finalizar su atención antes de llamar al siguiente paciente."
            );
        }

        ColaPrioridad cola = SigouamStore.colaTriage(getServletContext());
        if (cola.estaVacia()) {
            return ResultadoLlamado.error("No hay pacientes en espera en la cola de triage.");
        }

        String consultorio = trim(request.getParameter("consultorio"));
        if (consultorio.isEmpty()) consultorio = "Consultorio 02";

        Paciente siguiente = cola.atender();
        siguiente.setConsultorio(consultorio);
        SigouamStore.setPacienteEnAtencion(getServletContext(), siguiente);

        Consulta borrador = new Consulta(
                SigouamStore.nextId(getServletContext(), SigouamStore.SEQ_CONSULTA),
                siguiente);
        SigouamStore.setConsultaBorrador(getServletContext(), borrador);
        SigouamStore.deshacer(getServletContext()).vaciar();
        return ResultadoLlamado.ok(
                "Paciente #" + siguiente.getId() + " (" + siguiente.getNombre_o_curp() + ") llamado a " + consultorio + "."
        );
    }

    public static String validarNombre(String nombre) {
        String valor = trim(nombre);
        if (valor.isEmpty()) {
            return "El nombre del paciente es obligatorio.";
        }
        if (valor.length() > NOMBRE_MAX_LONGITUD) {
            return "El nombre del paciente no debe exceder " + NOMBRE_MAX_LONGITUD + " caracteres.";
        }
        if (!PATRON_NOMBRE.matcher(valor).matches()) {
            return "El nombre del paciente solo puede contener letras, espacios, acentos, ñ y guiones (sin números ni símbolos).";
        }
        return null;
    }

    public static String validarEdad(String edadTexto) {
        String valor = trim(edadTexto);
        if (valor.isEmpty()) {
            return "La edad del paciente es obligatoria.";
        }
        if (!PATRON_ENTERO.matcher(valor).matches()) {
            return "La edad debe ser un número entero válido (sin letras ni decimales).";
        }
        try {
            int edad = Integer.parseInt(valor);
            if (edad < EDAD_MINIMA || edad > EDAD_MAXIMA) {
                return "La edad debe ser un número entero entre " + EDAD_MINIMA + " y " + EDAD_MAXIMA + " años.";
            }
        } catch (NumberFormatException e) {
            return "La edad debe ser un número entero entre " + EDAD_MINIMA + " y " + EDAD_MAXIMA + " años.";
        }
        return null;
    }

    private static String trim(String v) {
        return v == null ? "" : v.trim();
    }

    private static int parseInt(String v, int def) {
        try {
            return Integer.parseInt(v);
        } catch (Exception e) {
            return def;
        }
    }

    private static final class ResultadoLlamado {
        final String error;
        final String mensaje;
        final boolean esConflicto;

        private ResultadoLlamado(String error, String mensaje, boolean esConflicto) {
            this.error = error;
            this.mensaje = mensaje;
            this.esConflicto = esConflicto;
        }

        static ResultadoLlamado ok(String mensaje) {
            return new ResultadoLlamado(null, mensaje, false);
        }

        static ResultadoLlamado error(String error) {
            return new ResultadoLlamado(error, null, false);
        }

        static ResultadoLlamado conflicto(String error) {
            return new ResultadoLlamado(error, null, true);
        }
    }
}
