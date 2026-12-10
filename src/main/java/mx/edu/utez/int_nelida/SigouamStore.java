package mx.edu.utez.int_nelida; // Paquete principal de la aplicación

import jakarta.servlet.ServletContext; // Contexto global compartido por toda la aplicación web
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.io.PrintWriter;
import mx.edu.utez.int_nelida.Adicionales.*; // Importa modelos y estructuras propias

/**
 * Acceso centralizado a las estructuras en memoria (ServletContext).
 */
public final class SigouamStore { // Clase "almacén": guarda y entrega los datos en memoria

    public static final String COLA_TRIAGE = "colaTriage"; // Llave de la cola de pacientes en triage
    public static final String COLA_FARMACIA = "colaFarmacia"; // Llave de la cola de recetas en farmacia
    public static final String PILA_HISTORIAL = "pilaHistorial"; // Llave de la pila de consultas terminadas
    public static final String PILA_DESHACER = "pilaDeshacer"; // Llave de la pila para deshacer acciones
    public static final String LISTA_MEDICAMENTOS = "listaMedicamentos"; // Llave del catálogo de medicamentos
    public static final String PACIENTE_ATENCION = "pacienteEnAtencion"; // Llave del paciente que se atiende ahora
    public static final String CONSULTA_BORRADOR = "consultaBorrador"; // Llave de la consulta en curso
    public static final String SEQ_PACIENTE = "seqPaciente"; // Llave del contador de ids de pacientes
    public static final String SEQ_MEDICAMENTO = "seqMedicamento"; // Llave del contador de ids de medicamentos
    public static final String SEQ_ACCION = "seqAccion"; // Llave del contador de ids de acciones
    public static final String SEQ_CONSULTA = "seqConsulta"; // Llave del contador de ids de consultas
    public static final String SEQ_RECETA = "seqReceta"; // Llave del contador de folios de recetas
    public static final String ATENDIDOS_DIA = "atendidosDia"; // Llave del total de pacientes atendidos hoy
    public static final String LOCK_SISTEMA = "sigouamLock"; // Candado de sincronización para operaciones críticas

    private SigouamStore() {} // Constructor privado: solo métodos estáticos

    public static synchronized void inicializar(ServletContext ctx) { // Crea las estructuras si todavía no existen
        if (ctx.getAttribute(LOCK_SISTEMA) == null) {
            ctx.setAttribute(LOCK_SISTEMA, new Object());
        }
        if (ctx.getAttribute(COLA_TRIAGE) == null) { // Si no existe la cola de triage
            ctx.setAttribute(COLA_TRIAGE, new ColaPrioridad()); // La crea vacía
        }
        if (ctx.getAttribute(COLA_FARMACIA) == null) { // Si no existe la cola de farmacia
            ctx.setAttribute(COLA_FARMACIA, new Cola<Receta>()); // La crea vacía
        }
        if (ctx.getAttribute(PILA_HISTORIAL) == null) { // Si no existe la pila de historial
            ctx.setAttribute(PILA_HISTORIAL, new Pila<Consulta>()); // La crea vacía
        }
        if (ctx.getAttribute(PILA_DESHACER) == null) { // Si no existe la pila de deshacer
            ctx.setAttribute(PILA_DESHACER, new Pila<AccionClinica>()); // La crea vacía
        }
        if (ctx.getAttribute(LISTA_MEDICAMENTOS) == null) { // Si no existe el catálogo
            Lista<Medicamento> meds = new Lista<>(); // Crea la lista de medicamentos
            meds.agregar(new Medicamento(1, "Ácido acetilsalicílico", 42, "Analgésico", "2027-06-01")); // Medicamento inicial 1
            meds.agregar(new Medicamento(2, "Atorvastatina", 120, "Cardiovascular", "2028-01-15")); // Medicamento inicial 2
            meds.agregar(new Medicamento(3, "Nitroglicerina", 80, "Cardiovascular", "2026-12-01")); // Medicamento inicial 3
            meds.agregar(new Medicamento(4, "Paracetamol", 200, "Analgésico", "2027-09-20")); // Medicamento inicial 4
            ctx.setAttribute(LISTA_MEDICAMENTOS, meds); // Guarda el catálogo en el contexto
            ctx.setAttribute(SEQ_MEDICAMENTO, 5); // El siguiente medicamento tendrá id 5
        }
        if (ctx.getAttribute(SEQ_PACIENTE) == null) ctx.setAttribute(SEQ_PACIENTE, 1); // Ids de pacientes inician en 1
        if (ctx.getAttribute(SEQ_ACCION) == null) ctx.setAttribute(SEQ_ACCION, 1); // Ids de acciones inician en 1
        if (ctx.getAttribute(SEQ_CONSULTA) == null) ctx.setAttribute(SEQ_CONSULTA, 1); // Ids de consultas inician en 1
        if (ctx.getAttribute(SEQ_RECETA) == null) ctx.setAttribute(SEQ_RECETA, 1000); // Folios de receta inician en 1000
        if (ctx.getAttribute(ATENDIDOS_DIA) == null) ctx.setAttribute(ATENDIDOS_DIA, 0); // Atendidos del día inician en 0
    }

    @SuppressWarnings("unchecked") // Silencia la advertencia del cast
    public static ColaPrioridad colaTriage(ServletContext ctx) { // Devuelve la cola de triage
        return (ColaPrioridad) ctx.getAttribute(COLA_TRIAGE); // La lee del contexto
    }

    @SuppressWarnings("unchecked") // Silencia la advertencia del cast genérico
    public static Cola<Receta> colaFarmacia(ServletContext ctx) { // Devuelve la cola de farmacia
        return (Cola<Receta>) ctx.getAttribute(COLA_FARMACIA); // La lee del contexto
    }

    @SuppressWarnings("unchecked") // Silencia la advertencia del cast genérico
    public static Pila<Consulta> historial(ServletContext ctx) { // Devuelve la pila de historial
        return (Pila<Consulta>) ctx.getAttribute(PILA_HISTORIAL); // La lee del contexto
    }

    @SuppressWarnings("unchecked") // Silencia la advertencia del cast genérico
    public static Pila<AccionClinica> deshacer(ServletContext ctx) { // Devuelve la pila de deshacer
        return (Pila<AccionClinica>) ctx.getAttribute(PILA_DESHACER); // La lee del contexto
    }

    @SuppressWarnings("unchecked") // Silencia la advertencia del cast genérico
    public static Lista<Medicamento> medicamentos(ServletContext ctx) { // Devuelve el catálogo de medicamentos
        return (Lista<Medicamento>) ctx.getAttribute(LISTA_MEDICAMENTOS); // Lo lee del contexto
    }

    public static Paciente pacienteEnAtencion(ServletContext ctx) { // Devuelve el paciente en consulta
        return (Paciente) ctx.getAttribute(PACIENTE_ATENCION); // Lo lee del contexto (puede ser null)
    }

    public static void setPacienteEnAtencion(ServletContext ctx, Paciente p) { // Cambia el paciente en consulta
        ctx.setAttribute(PACIENTE_ATENCION, p); // Lo guarda en el contexto
    }

    public static Consulta consultaBorrador(ServletContext ctx) { // Devuelve la consulta en curso
        return (Consulta) ctx.getAttribute(CONSULTA_BORRADOR); // La lee del contexto (puede ser null)
    }

    public static void setConsultaBorrador(ServletContext ctx, Consulta c) { // Cambia la consulta en curso
        ctx.setAttribute(CONSULTA_BORRADOR, c); // La guarda en el contexto
    }

    public static synchronized int nextId(ServletContext ctx, String key) { // Genera el siguiente id de un contador (seguro entre hilos)
        Integer actual = (Integer) ctx.getAttribute(key); // Lee el valor actual del contador
        if (actual == null) actual = 1; // Si no existe, empieza en 1
        ctx.setAttribute(key, actual + 1); // Guarda el contador incrementado
        return actual; // Devuelve el id a usar
    }

    public static void incrementarAtendidos(ServletContext ctx) { // Suma uno a los atendidos del día
        Integer n = (Integer) ctx.getAttribute(ATENDIDOS_DIA); // Lee el total actual
        if (n == null) n = 0; // Si no existe, parte de 0
        ctx.setAttribute(ATENDIDOS_DIA, n + 1); // Guarda el total + 1
    }

    public static int atendidosDia(ServletContext ctx) { // Devuelve los atendidos del día
        Integer n = (Integer) ctx.getAttribute(ATENDIDOS_DIA); // Lee el total
        return n == null ? 0 : n; // Si no existe devuelve 0
    }

    /*
     * ----- Búsquedas en el catálogo de medicamentos -----
     * Se usan MergeSort y BusquedaBinaria (Adicionales), hechos a mano.
     *
     * Nota: la lista de medicamentos siempre queda ordenada por ID, porque cada
     * medicamento nuevo se agrega al final con un ID consecutivo (nextId) y eliminar
     * no cambia el orden de los demás. Por eso la búsqueda por ID puede hacerse
     * directo sobre la lista y la posición encontrada es la misma que en la Lista.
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
    public static Medicamento[] medicamentosDisponibles(ServletContext ctx) {
        Lista<Medicamento> todos = medicamentos(ctx);
        int count = 0;
        for (int i = 0; i < todos.tamanio(); i++) {
            if (todos.obtener(i).getCantidad() > 0) {
                count++;
            }
        }
        Medicamento[] disponibles = new Medicamento[count];
        int idx = 0;
        for (int i = 0; i < todos.tamanio(); i++) {
            Medicamento m = todos.obtener(i);
            if (m.getCantidad() > 0) {
                disponibles[idx++] = m;
            }
        }
        return disponibles;
    }

    /** Escapa caracteres especiales para imprimir texto de forma segura en HTML y atributos. */
    public static String escHtml(String texto) {
        if (texto == null) return "";
        StringBuilder sb = new StringBuilder(texto.length());
        for (int i = 0; i < texto.length(); i++) {
            char c = texto.charAt(i);
            switch (c) {
                case '&': sb.append("&amp;"); break;
                case '<': sb.append("&lt;"); break;
                case '>': sb.append("&gt;"); break;
                case '"': sb.append("&quot;"); break;
                case '\'': sb.append("&#39;"); break;
                default: sb.append(c);
            }
        }
        return sb.toString();
    }

    /** Escapa un texto para incrustarlo dentro de una cadena JSON. */
    public static String escJson(String texto) {
        if (texto == null) return "";
        StringBuilder sb = new StringBuilder(texto.length());
        for (int i = 0; i < texto.length(); i++) {
            char c = texto.charAt(i);
            switch (c) {
                case '\\': sb.append("\\\\"); break;
                case '"': sb.append("\\\""); break;
                case '\n': sb.append("\\n"); break;
                case '\r': sb.append("\\r"); break;
                case '\t': sb.append("\\t"); break;
                default: sb.append(c);
            }
        }
        return sb.toString();
    }

    /** Devuelve el objeto de bloqueo compartido del contexto para serializar operaciones concurrentes. */
    public static Object obtenerLock(ServletContext ctx) {
        Object lock = ctx.getAttribute(LOCK_SISTEMA);
        if (lock == null) {
            inicializar(ctx);
            lock = ctx.getAttribute(LOCK_SISTEMA);
        }
        return lock;
    }

    /** Indica si la petición HTTP proviene de una llamada AJAX/Fetch. */
    public static boolean esAjax(HttpServletRequest request) {
        return "XMLHttpRequest".equals(request.getHeader("X-Requested-With"));
    }

    /** Envía una respuesta JSON estándar {exito, mensaje} con el código HTTP apropiado. */
    public static void responderJson(HttpServletResponse response, boolean exito, String mensaje) throws IOException {
        responderJson(response, exito ? HttpServletResponse.SC_OK : HttpServletResponse.SC_BAD_REQUEST, exito, mensaje);
    }

    /** Envía una respuesta JSON estándar {exito, mensaje} con código HTTP explícito. */
    public static void responderJson(HttpServletResponse response, int status, boolean exito, String mensaje) throws IOException {
        response.setContentType("application/json");
        response.setCharacterEncoding("UTF-8");
        response.setStatus(status);
        PrintWriter out = response.getWriter();
        out.print("{\"exito\":" + exito + ",\"mensaje\":\"" + escJson(mensaje) + "\"}");
        out.flush();
    }
}
