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
import java.util.regex.Pattern; // Expresiones regulares para validar textos

@WebServlet(name = "TriageServlet", urlPatterns = "/triage") // Atiende las peticiones a /triage
public class TriageServlet extends HttpServlet { // Servlet que maneja la cola de triage

    public static final int EDAD_MINIMA = 1; // Edad mínima permitida
    public static final int EDAD_MAXIMA = 120; // Edad máxima permitida
    public static final int NOMBRE_MAX_LONGITUD = 120; // Largo máximo del nombre

    private static final Pattern PATRON_NOMBRE = Pattern.compile("^[\\p{L}]+(?:(?:\\s+|-)[\\p{L}]+)*$"); // Nombre: solo letras, separadas por espacios o guiones
    private static final Pattern PATRON_ENTERO = Pattern.compile("^-?\\d+$"); // Número entero (con signo opcional)

    @Override // Sobrescribe el método de HttpServlet
    protected void doPost(HttpServletRequest request, HttpServletResponse response) // Atiende peticiones POST
            throws ServletException, IOException { // Puede lanzar estas excepciones
        request.setCharacterEncoding("UTF-8"); // Lee los parámetros con acentos correctamente
        SigouamStore.inicializar(getServletContext()); // Asegura que las estructuras existan

        String accion = trim(request.getParameter("accion")); // Lee la acción enviada por el formulario
        String error = null; // Mensaje de error (null si todo sale bien)
        int errorStatus = HttpServletResponse.SC_BAD_REQUEST; // Código HTTP del error (400 por defecto)
        String mensajeExito = "Operación realizada correctamente."; // Mensaje que se muestra si sale bien

        synchronized (SigouamStore.obtenerLock(getServletContext())) { // Bloquea el sistema para que dos peticiones no choquen
            switch (accion) { // Decide qué hacer según la acción
                case "registrar": // Alta de paciente
                    error = registrar(request); // Registra el paciente
                    mensajeExito = "Paciente registrado en la cola de triage."; // Mensaje de éxito
                    break; // Sale del switch
                case "actualizar": // Edición de paciente
                    error = actualizar(request); // Actualiza el paciente
                    mensajeExito = "Datos del paciente actualizados."; // Mensaje de éxito
                    break; // Sale del switch
                case "eliminar": // Baja de paciente
                    error = eliminar(request); // Elimina el paciente
                    mensajeExito = "Paciente eliminado de la cola."; // Mensaje de éxito
                    break; // Sale del switch
                case "llamar": // Llamar al siguiente paciente
                    ResultadoLlamado res = llamar(request); // Llama al siguiente paciente
                    error = res.error; // Guarda el error (si hubo)
                    if (res.esConflicto) { // Si ya había un paciente en consulta
                        errorStatus = HttpServletResponse.SC_CONFLICT; // Usa el código 409 (conflicto)
                    }
                    mensajeExito = res.mensaje; // Mensaje de éxito
                    break; // Sale del switch
                default: // Acción desconocida
                    error = "La acción solicitada no es válida."; // Mensaje de acción inválida
                    break; // Sale del switch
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

        if (error != null) { // Si hubo error
            String attr = "llamar".equals(accion) ? "errorLlamarTriage" : "errorTriage"; // Elige dónde mostrarlo según la acción
            request.getSession().setAttribute(attr, error); // Lo guarda en la sesión para mostrarlo en la vista
        }
        response.sendRedirect(request.getContextPath() + "/index.jsp?vista=triage"); // Regresa a la vista de triage
    }

    private String registrar(HttpServletRequest request) { // Agrega un paciente a la cola de triage
        String nombre = trim(request.getParameter("nombre")); // Nombre del paciente
        String genero = trim(request.getParameter("genero")); // Género
        String motivo = trim(request.getParameter("motivo")); // Motivo de consulta
        String edadTexto = trim(request.getParameter("edad")); // Edad en texto
        int prioridad = parseInt(request.getParameter("prioridad"), 2); // Prioridad (2 = media si no viene)

        String errNombre = validarNombre(nombre); // Valida el nombre
        if (errNombre != null) return errNombre; // Si es inválido devuelve el error

        String errEdad = validarEdad(edadTexto); // Valida la edad
        if (errEdad != null) return errEdad; // Si es inválida devuelve el error
        int edad = Integer.parseInt(edadTexto); // Convierte la edad a número

        if (genero.isEmpty()) return "El género es obligatorio."; // El género es obligatorio
        if (motivo.isEmpty()) return "El motivo de consulta es obligatorio."; // El motivo es obligatorio
        if (prioridad < 1 || prioridad > 3) prioridad = 2; // Si la prioridad no es 1, 2 o 3 usa media

        int id = SigouamStore.nextId(getServletContext(), SigouamStore.SEQ_PACIENTE); // Genera el id del paciente
        Paciente p = new Paciente(id, nombre, edad, genero, motivo, prioridad); // Crea el paciente con sus datos
        SigouamStore.colaTriage(getServletContext()).agregar(p); // Lo agrega a la cola de prioridad
        return null; // Sin error
    }

    private String actualizar(HttpServletRequest request) { // Modifica los datos de un paciente en espera
        int id = parseInt(request.getParameter("id"), -1); // Id del paciente a editar
        if (id < 0) return "Identificador de paciente no válido."; // Si no es válido devuelve error

        ColaPrioridad cola = SigouamStore.colaTriage(getServletContext()); // Cola de triage
        Paciente existente = cola.buscarPorId(id); // Busca al paciente
        if (existente == null) return "No se encontró el paciente que deseas actualizar."; // Si no está devuelve error

        String nombre = trim(request.getParameter("nombre")); // Nuevo nombre
        String genero = trim(request.getParameter("genero")); // Nuevo género
        String motivo = trim(request.getParameter("motivo")); // Nuevo motivo
        String edadTexto = trim(request.getParameter("edad")); // Nueva edad en texto
        int prioridad = parseInt(request.getParameter("prioridad"), existente.getPrioridad()); // Nueva prioridad (o la que tenía)

        String errNombre = validarNombre(nombre); // Valida el nombre
        if (errNombre != null) return errNombre; // Si es inválido devuelve el error

        String errEdad = validarEdad(edadTexto); // Valida la edad
        if (errEdad != null) return errEdad; // Si es inválida devuelve el error
        int edad = Integer.parseInt(edadTexto); // Convierte la edad a número

        if (genero.isEmpty()) return "El género es obligatorio."; // El género es obligatorio
        if (motivo.isEmpty()) return "El motivo de consulta es obligatorio."; // El motivo es obligatorio
        if (prioridad < 1 || prioridad > 3) prioridad = existente.getPrioridad(); // Si la prioridad no es válida conserva la anterior

        existente.setNombre_o_curp(nombre); // Actualiza el nombre
        existente.setGenero(genero); // Actualiza el género
        existente.setMotivo(motivo); // Actualiza el motivo
        existente.setEdad(edad); // Actualiza la edad
        existente.setPrioridad(prioridad); // Actualiza la prioridad
        cola.actualizar(existente); // Reacomoda al paciente en la cola
        return null; // Sin error
    }

    private String eliminar(HttpServletRequest request) { // Quita un paciente de la cola
        int id = parseInt(request.getParameter("id"), -1); // Id del paciente a eliminar
        if (id < 0) return "Identificador de paciente no válido."; // Si no es válido devuelve error
        boolean eliminado = SigouamStore.colaTriage(getServletContext()).eliminarPorId(id); // Lo quita de la cola
        return eliminado ? null : "El paciente ya no se encuentra en la cola."; // Error si ya no estaba
    }

    private ResultadoLlamado llamar(HttpServletRequest request) { // Pasa al paciente más urgente a consultorio
        Paciente actualEnAtencion = SigouamStore.pacienteEnAtencion(getServletContext()); // Paciente que está en consulta
        if (actualEnAtencion != null) { // Si ya hay uno
            return ResultadoLlamado.conflicto( // Devuelve conflicto
                    "Ya hay un paciente en atención en el consultorio médico. Debes finalizar su atención antes de llamar al siguiente paciente." // Mensaje para finalizar primero la consulta
            );
        }

        ColaPrioridad cola = SigouamStore.colaTriage(getServletContext()); // Cola de triage
        if (cola.estaVacia()) { // Si está vacía
            return ResultadoLlamado.error("No hay pacientes en espera en la cola de triage."); // Devuelve error
        }

        String consultorio = trim(request.getParameter("consultorio")); // Consultorio al que se llama
        if (consultorio.isEmpty()) consultorio = "Consultorio 02"; // Si no viene usa el Consultorio 02

        Paciente siguiente = cola.atender(); // Saca al paciente de mayor prioridad
        siguiente.setConsultorio(consultorio); // Le asigna el consultorio
        SigouamStore.setPacienteEnAtencion(getServletContext(), siguiente); // Lo marca como paciente en atención

        Consulta borrador = new Consulta( // Crea la consulta en borrador
                SigouamStore.nextId(getServletContext(), SigouamStore.SEQ_CONSULTA), // con un id nuevo
                siguiente); // para este paciente
        SigouamStore.setConsultaBorrador(getServletContext(), borrador); // La guarda como consulta en curso
        SigouamStore.deshacer(getServletContext()).vaciar(); // Vacía la pila de indicaciones de la consulta anterior
        return ResultadoLlamado.ok( // Devuelve éxito
                "Paciente #" + siguiente.getId() + " (" + siguiente.getNombre_o_curp() + ") llamado a " + consultorio + "." // Mensaje con el paciente y el consultorio
        );
    }

    public static String validarNombre(String nombre) { // Valida el nombre del paciente
        String valor = trim(nombre); // Quita espacios
        if (valor.isEmpty()) { // Si está vacío
            return "El nombre del paciente es obligatorio."; // Mensaje de nombre obligatorio
        }
        if (valor.length() > NOMBRE_MAX_LONGITUD) { // Si es demasiado largo
            return "El nombre del paciente no debe exceder " + NOMBRE_MAX_LONGITUD + " caracteres."; // Mensaje de largo máximo
        }
        if (!PATRON_NOMBRE.matcher(valor).matches()) { // Si tiene números o símbolos
            return "El nombre del paciente solo puede contener letras, espacios, acentos, ñ y guiones (sin números ni símbolos)."; // Mensaje de caracteres permitidos
        }
        return null; // Nombre válido
    }

    public static String validarEdad(String edadTexto) { // Valida la edad del paciente
        String valor = trim(edadTexto); // Quita espacios
        if (valor.isEmpty()) { // Si está vacía
            return "La edad del paciente es obligatoria."; // Mensaje de edad obligatoria
        }
        if (!PATRON_ENTERO.matcher(valor).matches()) { // Si no es un número entero
            return "La edad debe ser un número entero válido (sin letras ni decimales)."; // Mensaje de número inválido
        }
        try { // Intenta convertirla
            int edad = Integer.parseInt(valor); // Convierte el texto a número
            if (edad < EDAD_MINIMA || edad > EDAD_MAXIMA) { // Si está fuera del rango
                return "La edad debe ser un número entero entre " + EDAD_MINIMA + " y " + EDAD_MAXIMA + " años."; // Mensaje del rango permitido
            }
        } catch (NumberFormatException e) { // Si el número es demasiado grande
            return "La edad debe ser un número entero entre " + EDAD_MINIMA + " y " + EDAD_MAXIMA + " años."; // Mensaje del rango permitido
        }
        return null; // Edad válida
    }

    private static String trim(String v) { // Quita espacios de un texto
        return v == null ? "" : v.trim(); // Si es null regresa vacío; si no, sin espacios en los extremos
    }

    private static int parseInt(String v, int def) { // Convierte texto a número con valor por defecto
        try { // Intenta convertir
            return Integer.parseInt(v); // Devuelve el número
        } catch (Exception e) { // Si no es número
            return def; // Devuelve el valor por defecto
        }
    }

    private static final class ResultadoLlamado { // Resultado de llamar paciente
        final String error; // Error (null si salió bien)
        final String mensaje; // Mensaje de éxito
        final boolean esConflicto; // true si ya había un paciente en consulta

        private ResultadoLlamado(String error, String mensaje, boolean esConflicto) { // Constructor privado
            this.error = error; // Guarda el error
            this.mensaje = mensaje; // Guarda el mensaje
            this.esConflicto = esConflicto; // Guarda si es conflicto
        }

        static ResultadoLlamado ok(String mensaje) { // Crea un resultado exitoso
            return new ResultadoLlamado(null, mensaje, false); // Sin error y con mensaje
        }

        static ResultadoLlamado error(String error) { // Crea un resultado con error
            return new ResultadoLlamado(error, null, false); // Con error y sin mensaje
        }

        static ResultadoLlamado conflicto(String error) { // Crea un resultado de conflicto
            return new ResultadoLlamado(error, null, true); // Con error y marcado como conflicto
        }
    }
}
