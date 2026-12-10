package mx.edu.utez.int_nelida; // Paquete principal de la aplicación

import jakarta.servlet.ServletContext; // Contexto global compartido por toda la aplicación web
import jakarta.servlet.http.HttpServletRequest; // Petición HTTP (para saber si es AJAX)
import jakarta.servlet.http.HttpServletResponse; // Respuesta HTTP (para responder JSON)
import java.io.IOException; // Excepción de entrada/salida
import java.io.PrintWriter; // Escritor de texto de la respuesta
import java.sql.SQLException; // Error de base de datos
import java.util.HashMap; // Mapa llave -> valor
import java.util.Map; // Interfaz de mapa
import mx.edu.utez.int_nelida.Adicionales.*; // Importa modelos y estructuras propias
import mx.edu.utez.int_nelida.bd.BdException; // Error de BD sin "throws"
import mx.edu.utez.int_nelida.bd.ConsultaDao; // Consultas e indicaciones en la BD
import mx.edu.utez.int_nelida.bd.MedicamentoDao; // Inventario en la BD
import mx.edu.utez.int_nelida.bd.PacienteDao; // Pacientes en la BD
import mx.edu.utez.int_nelida.bd.RecetaDao; // Recetas en la BD

/**
 * Acceso centralizado a los datos del sistema.
 *
 * Los datos viven en MySQL. Cada vez que una página o servlet pide la cola de triage,
 * la cola de farmacia, las pilas o el inventario, se leen de la base de datos y se
 * cargan en las MISMAS estructuras propias de antes (ColaPrioridad, Cola, Pila, Lista).
 * Así varias computadoras ven los mismos datos y nada se pierde al reiniciar Tomcat.
 *
 * Para no repetir consultas, lo leído se guarda solo mientras dura la petición actual
 * (CachePeticionFilter lo borra al empezar y al terminar cada petición). Después de
 * guardar algo en la BD se llama a invalidar() para que la siguiente lectura sea fresca.
 */
public final class SigouamStore { // Clase "almacén": entrega los datos cargados de la BD

    public static final String LOCK_SISTEMA = "sigouamLock"; // Candado de sincronización para operaciones críticas

    /** Datos ya leídos en la petición actual (cada hilo de Tomcat atiende una petición a la vez). */
    private static final ThreadLocal<Map<String, Object>> CACHE = ThreadLocal.withInitial(HashMap::new); // Un mapa por hilo

    private SigouamStore() {} // Constructor privado: solo métodos estáticos

    public static synchronized void inicializar(ServletContext ctx) { // Crea el candado si todavía no existe
        if (ctx.getAttribute(LOCK_SISTEMA) == null) { // Si todavía no existe el candado del sistema
            ctx.setAttribute(LOCK_SISTEMA, new Object()); // Lo crea (un objeto que sirve de candado)
        }
    }

    /** Olvida lo leído para que la siguiente lectura vuelva a ir a la BD. */
    public static void invalidar() { // Se llama después de guardar cambios
        CACHE.get().clear(); // Vacía el mapa de la petición actual
    }

    /** Libera la memoria del hilo al terminar la petición. */
    public static void terminarPeticion() { // Lo llama CachePeticionFilter
        CACHE.remove(); // Quita el mapa del hilo
    }

    /** Lee un dato de la BD una sola vez por petición. */
    @SuppressWarnings("unchecked") // El tipo lo garantiza cada método que llama
    private static <T> T cargar(String llave, Cargador<T> cargador) { // Devuelve el dato guardado o lo lee
        Map<String, Object> cache = CACHE.get(); // Datos de esta petición
        if (cache.containsKey(llave)) return (T) cache.get(llave); // Ya se leyó (aunque sea null)
        try { // Intenta leer de la BD
            T valor = cargador.cargar(); // Consulta la BD
            cache.put(llave, valor); // Lo guarda para el resto de la petición
            return valor; // Lo devuelve
        } catch (SQLException e) { // Si la BD falló
            throw new BdException("No se pudo leer " + llave + " de la base de datos: " + e.getMessage(), e); // Error sin "throws"
        }
    }

    private interface Cargador<T> { // Algo que lee un dato de la BD
        T cargar() throws SQLException; // Puede fallar con SQLException
    }

    /** Pacientes en espera dentro de la cola de prioridad (alta primero; misma prioridad, por llegada). */
    public static ColaPrioridad colaTriage(ServletContext ctx) { // Devuelve la cola de triage
        return cargar("colaTriage", () -> { // Lee una vez por petición
            ColaPrioridad cola = new ColaPrioridad(); // Cola vacía
            for (Paciente p : PacienteDao.listarEnEspera()) cola.agregar(p); // Encola en orden de llegada: la cola los acomoda por prioridad
            return cola; // Devuelve la cola llena
        });
    }

    /** Recetas pendientes en la cola FIFO de farmacia. */
    public static Cola<Receta> colaFarmacia(ServletContext ctx) { // Devuelve la cola de farmacia
        return cargar("colaFarmacia", () -> { // Lee una vez por petición
            Cola<Receta> cola = new Cola<>(); // Cola vacía
            for (Receta r : RecetaDao.listarPendientes()) cola.agregar(r); // La más antigua queda al frente
            return cola; // Devuelve la cola llena
        });
    }

    /** Consultas finalizadas hoy en la pila del historial (la más reciente en la cima). */
    public static Pila<Consulta> historial(ServletContext ctx) { // Devuelve la pila de historial
        return cargar("historial", () -> { // Lee una vez por petición
            Pila<Consulta> pila = new Pila<>(); // Pila vacía
            for (Consulta c : ConsultaDao.listarHistorialDelDia()) pila.push(c); // Apila de la más antigua a la más reciente
            return pila; // Devuelve la pila llena
        });
    }

    /** Indicaciones de la consulta en curso en la pila de deshacer (la última en la cima). */
    public static Pila<AccionClinica> deshacer(ServletContext ctx) { // Devuelve la pila de deshacer
        return cargar("deshacer", () -> { // Lee una vez por petición
            Pila<AccionClinica> pila = new Pila<>(); // Pila vacía
            Consulta borrador = consultaBorrador(ctx); // Consulta en curso
            if (borrador != null) { // Si hay una
                Lista<AccionClinica> acciones = borrador.getAcciones(); // Sus indicaciones en orden
                for (int i = 0; i < acciones.tamanio(); i++) pila.push(acciones.obtener(i)); // Las apila en orden
            }
            return pila; // Devuelve la pila
        });
    }

    /** Inventario de medicamentos activos, ordenado por id. */
    public static Lista<Medicamento> medicamentos(ServletContext ctx) { // Devuelve el catálogo de medicamentos
        return cargar("medicamentos", MedicamentoDao::listarActivos); // Lee una vez por petición
    }

    public static Paciente pacienteEnAtencion(ServletContext ctx) { // Devuelve el paciente en consulta
        return cargar("pacienteEnAtencion", PacienteDao::buscarEnAtencion); // Puede ser null
    }

    public static Consulta consultaBorrador(ServletContext ctx) { // Devuelve la consulta en curso
        return cargar("consultaBorrador", ConsultaDao::buscarBorrador); // Puede ser null
    }

    public static int atendidosDia(ServletContext ctx) { // Devuelve los atendidos del día
        Integer n = cargar("atendidosDia", ConsultaDao::contarAtendidosHoy); // Consultas finalizadas hoy
        return n == null ? 0 : n; // Si no hay dato devuelve 0
    }

    /*
     * ----- Búsquedas en el catálogo de medicamentos -----
     * Se usan MergeSort y BusquedaBinaria (Adicionales), hechos a mano.
     *
     * Nota: la lista de medicamentos siempre queda ordenada por ID, porque se lee de
     * la BD con ORDER BY id_medicamento. Por eso la búsqueda binaria por ID puede
     * hacerse directo sobre la lista y la posición encontrada es la misma que en la Lista.
     */

    /** Copia del catálogo en un arreglo, ordenada con MergeSort por el campo indicado. */
    public static Medicamento[] medicamentosOrdenados(ServletContext ctx, String campo, boolean ascendente) { // Devuelve el catálogo ordenado
        Medicamento[] arr = medicamentos(ctx).aArreglo(new Medicamento[0]); // Copia la lista a un arreglo
        MergeSort.ordenar(arr, MergeSort.criterioMedicamento(campo), ascendente); // Lo ordena con el criterio elegido
        return arr; // Devuelve el arreglo ordenado
    }

    public static Medicamento buscarMedicamentoPorId(ServletContext ctx, int id) { // Busca un medicamento por id
        int idx = indiceMedicamento(ctx, id); // Obtiene su posición con búsqueda binaria
        return idx < 0 ? null : medicamentos(ctx).obtener(idx); // Devuelve el medicamento o null
    }

    /** Búsqueda binaria por nombre exacto (sin importar mayúsculas). */
    public static Medicamento buscarMedicamentoPorNombre(ServletContext ctx, String nombre) { // Busca un medicamento por nombre
        if (nombre == null) return null; // Sin nombre no hay búsqueda
        Medicamento[] porNombre = medicamentosOrdenados(ctx, "nombre", true); // Ordena el catálogo por nombre
        int idx = BusquedaBinaria.buscar(porNombre, BusquedaBinaria.medicamentoConNombre(nombre)); // Búsqueda binaria del nombre
        return idx < 0 ? null : porNombre[idx]; // Devuelve el medicamento o null
    }

    /** Búsqueda binaria de todos los medicamentos cuyo nombre empieza con el texto dado. */
    public static Medicamento[] buscarMedicamentosPorPrefijo(ServletContext ctx, String texto) { // Busca por inicio del nombre
        if (texto == null || texto.trim().isEmpty()) return new Medicamento[0]; // Texto vacío: sin resultados
        Medicamento[] porNombre = medicamentosOrdenados(ctx, "nombre", true); // Ordena el catálogo por nombre
        BusquedaBinaria.Objetivo<Medicamento> objetivo = BusquedaBinaria.medicamentoQueEmpiezaCon(texto); // Objetivo de búsqueda por prefijo

        int primero = BusquedaBinaria.buscarPrimero(porNombre, objetivo); // Posición de la primera coincidencia
        if (primero < 0) return new Medicamento[0]; // Ninguna coincidencia: arreglo vacío

        // Todas las coincidencias están juntas a partir de "primero"
        int ultimo = primero; // Posición de la última coincidencia (inicia en la primera)
        while (ultimo + 1 < porNombre.length && objetivo.compararCon(porNombre[ultimo + 1]) == 0) { // Mientras el siguiente también coincida
            ultimo++; // Avanza la última coincidencia
        }
        Medicamento[] resultado = new Medicamento[ultimo - primero + 1]; // Arreglo del tamaño de las coincidencias
        for (int i = 0; i < resultado.length; i++) { // Recorre cada coincidencia
            resultado[i] = porNombre[primero + i]; // La copia al resultado
        }
        return resultado; // Devuelve los medicamentos encontrados
    }

    /** Búsqueda binaria por ID; regresa la posición en la Lista o -1. */
    public static int indiceMedicamento(ServletContext ctx, int id) { // Obtiene la posición de un medicamento por id
        Medicamento[] porId = medicamentos(ctx).aArreglo(new Medicamento[0]); // Copia la lista (ya ordenada por id)
        return BusquedaBinaria.buscar(porId, BusquedaBinaria.medicamentoConId(id)); // Búsqueda binaria del id
    }

    /** Devuelve un arreglo con los medicamentos que tienen existencias mayores a cero. */
    public static Medicamento[] medicamentosDisponibles(ServletContext ctx) { // Devuelve los medicamentos que tienen existencias
        Lista<Medicamento> todos = medicamentos(ctx); // Catálogo completo
        int count = 0; // Contador de medicamentos con existencias
        for (int i = 0; i < todos.tamanio(); i++) { // Recorre el catálogo
            if (todos.obtener(i).getCantidad() > 0) { // Si tiene existencias
                count++; // Lo cuenta
            }
        }
        Medicamento[] disponibles = new Medicamento[count]; // Arreglo del tamaño exacto
        int idx = 0; // Posición donde se guarda el siguiente
        for (int i = 0; i < todos.tamanio(); i++) { // Recorre de nuevo el catálogo
            Medicamento m = todos.obtener(i); // Medicamento actual
            if (m.getCantidad() > 0) { // Si tiene existencias
                disponibles[idx++] = m; // Lo guarda y avanza la posición
            }
        }
        return disponibles; // Devuelve los disponibles
    }

    /** Escapa caracteres especiales para imprimir texto de forma segura en HTML y atributos. */
    public static String escHtml(String texto) { // Escapa texto para mostrarlo en HTML sin riesgo
        if (texto == null) return ""; // Si es null devuelve texto vacío
        StringBuilder sb = new StringBuilder(texto.length()); // Texto de salida
        for (int i = 0; i < texto.length(); i++) { // Recorre cada carácter
            char c = texto.charAt(i); // Carácter actual
            switch (c) { // Revisa si es especial
                case '&': sb.append("&amp;"); break; // & se escribe como &amp;
                case '<': sb.append("&lt;"); break; // < se escribe como &lt;
                case '>': sb.append("&gt;"); break; // > se escribe como &gt;
                case '"': sb.append("&quot;"); break; // Comilla doble se escribe como &quot;
                case '\'': sb.append("&#39;"); break; // Comilla simple se escribe como &#39;
                default: sb.append(c); // Cualquier otro carácter se copia igual
            }
        }
        return sb.toString(); // Devuelve el texto escapado
    }

    /** Escapa un texto para incrustarlo dentro de una cadena JSON. */
    public static String escJson(String texto) { // Escapa texto para meterlo en un JSON
        if (texto == null) return ""; // Si es null devuelve texto vacío
        StringBuilder sb = new StringBuilder(texto.length()); // Texto de salida
        for (int i = 0; i < texto.length(); i++) { // Recorre cada carácter
            char c = texto.charAt(i); // Carácter actual
            switch (c) { // Revisa si es especial
                case '\\': sb.append("\\\\"); break; // Diagonal invertida se duplica
                case '"': sb.append("\\\""); break; // Comilla doble se escapa
                case '\n': sb.append("\\n"); break; // Salto de línea como \n
                case '\r': sb.append("\\r"); break; // Retorno de carro como \r
                case '\t': sb.append("\\t"); break; // Tabulador como \t
                default: sb.append(c); // Cualquier otro carácter se copia igual
            }
        }
        return sb.toString(); // Devuelve el texto escapado
    }

    /** Devuelve el objeto de bloqueo compartido del contexto para serializar operaciones concurrentes. */
    public static Object obtenerLock(ServletContext ctx) { // Devuelve el candado compartido del sistema
        Object lock = ctx.getAttribute(LOCK_SISTEMA); // Lo lee del contexto
        if (lock == null) { // Si no existe
            inicializar(ctx); // Inicializa las estructuras (lo crea)
            lock = ctx.getAttribute(LOCK_SISTEMA); // Lo vuelve a leer
        }
        return lock; // Devuelve el candado
    }

    /** Indica si la petición HTTP proviene de una llamada AJAX/Fetch. */
    public static boolean esAjax(HttpServletRequest request) { // Indica si la petición viene del JavaScript (AJAX)
        return "XMLHttpRequest".equals(request.getHeader("X-Requested-With")); // El JS manda el encabezado X-Requested-With
    }

    /** Envía una respuesta JSON estándar {exito, mensaje} con el código HTTP apropiado. */
    public static void responderJson(HttpServletResponse response, boolean exito, String mensaje) throws IOException { // Responde JSON con 200 si salió bien o 400 si no
        responderJson(response, exito ? HttpServletResponse.SC_OK : HttpServletResponse.SC_BAD_REQUEST, exito, mensaje); // Llama a la versión con código HTTP
    }

    /** Envía una respuesta JSON estándar {exito, mensaje} con código HTTP explícito. */
    public static void responderJson(HttpServletResponse response, int status, boolean exito, String mensaje) throws IOException { // Responde JSON con el código HTTP indicado
        response.setContentType("application/json"); // Indica que la respuesta es JSON
        response.setCharacterEncoding("UTF-8"); // En UTF-8 para los acentos
        response.setStatus(status); // Código HTTP de la respuesta
        PrintWriter out = response.getWriter(); // Escritor de la respuesta
        out.print("{\"exito\":" + exito + ",\"mensaje\":\"" + escJson(mensaje) + "\"}"); // Escribe {"exito":..., "mensaje":"..."}
        out.flush(); // Envía la respuesta
    }

    /** Resultado de intentar llamar al siguiente paciente de triage a consulta. */
    public static final class ResultadoLlamado { // Resultado de llamar paciente
        public final String error; // Error (null si salió bien)
        public final String mensaje; // Mensaje de éxito
        public final boolean esConflicto; // true si ya había un paciente en consulta

        private ResultadoLlamado(String error, String mensaje, boolean esConflicto) { // Constructor privado
            this.error = error; // Guarda el error
            this.mensaje = mensaje; // Guarda el mensaje
            this.esConflicto = esConflicto; // Guarda si es conflicto
        }

        public static ResultadoLlamado ok(String mensaje) { // Crea un resultado exitoso
            return new ResultadoLlamado(null, mensaje, false); // Sin error y con mensaje
        }

        public static ResultadoLlamado error(String error) { // Crea un resultado con error
            return new ResultadoLlamado(error, null, false); // Con error y sin mensaje
        }

        public static ResultadoLlamado conflicto(String error) { // Crea un resultado de conflicto
            return new ResultadoLlamado(error, null, true); // Con error y marcado como conflicto
        }
    }

    /**
     * Pasa al siguiente paciente de la cola de triage a consulta médica.
     * Debe llamarse dentro de un bloque sincronizado con {@link #obtenerLock(ServletContext)}.
     */
    public static ResultadoLlamado llamarSiguientePaciente(ServletContext ctx, String consultorioSolicitado) throws SQLException { // Pasa al paciente más urgente a consultorio
        String mensajeConflicto = "Ya hay un paciente en revisión en el consultorio médico. Debes terminar su consulta antes de llamar a otro paciente."; // Mensaje para finalizar primero la consulta
        Paciente actualEnAtencion = pacienteEnAtencion(ctx); // Paciente que está en consulta
        if (actualEnAtencion != null) { // Si ya hay uno en revisión
            return ResultadoLlamado.conflicto(mensajeConflicto); // Devuelve conflicto
        }

        ColaPrioridad cola = colaTriage(ctx); // Cola de triage
        if (cola.estaVacia()) { // Si está vacía
            return ResultadoLlamado.error("No hay pacientes en espera en la cola de triage."); // Devuelve error
        }

        String consultorio = consultorioSolicitado == null ? "" : consultorioSolicitado.trim(); // Consultorio al que se llama
        if (consultorio.isEmpty()) consultorio = "Consultorio 02"; // Si no viene usa el Consultorio 02
        if (consultorio.length() > 50) consultorio = consultorio.substring(0, 50); // Cabe en la columna de la BD

        Paciente siguiente = cola.atender(); // Saca al paciente de mayor prioridad
        // En la BD: lo pasa a "en atención" y abre su consulta en borrador (con la pila de deshacer vacía), todo en una transacción
        String errorBd = PacienteDao.llamar(siguiente, consultorio); // null si salió bien
        if (errorBd != null) { // Si otra computadora se adelantó
            return errorBd.startsWith("Ya hay") ? ResultadoLlamado.conflicto(mensajeConflicto) : ResultadoLlamado.error(errorBd); // Conflicto (409) o error normal
        }
        return ResultadoLlamado.ok( // Devuelve éxito
                "Paciente #" + siguiente.getId() + " (" + siguiente.getNombre_o_curp() + ")" // Mensaje con el paciente y el consultorio
        );
    }
}
