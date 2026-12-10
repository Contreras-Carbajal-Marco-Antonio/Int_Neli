package mx.edu.utez.int_nelida.auth; // Paquete de las clases de inicio de sesión

/**
 * Qué puede ver y usar cada rol.
 *
 *   recepcionista -> Triage
 *   doctor        -> Atender (lista de espera para llamar paciente), Consultorio e Historial
 *   farmacia      -> Farmacia y Administración (inventario de medicamentos)
 */
public final class Permisos { // Clase que decide qué puede ver cada rol

    public static final String DOCTOR = "doctor"; // Nombre del rol doctor
    public static final String FARMACIA = "farmacia"; // Nombre del rol farmacia
    public static final String RECEPCIONISTA = "recepcionista"; // Nombre del rol recepcionista

    /** Atributo de sesión donde se guarda el Rol del usuario que inició sesión. */
    public static final String SESION_ROL = "rolSesion"; // Llave con la que se guarda el rol en la sesión

    private Permisos() {} // Constructor privado: solo métodos estáticos

    /** ¿El rol puede abrir la vista (parámetro "vista" de index.jsp)? */
    public static boolean puedeVerVista(String rol, String vista) { // Revisa si el rol puede abrir una vista
        if (rol == null || vista == null) return false; // Sin rol o sin vista no hay permiso
        switch (vista) { // Evalúa la vista solicitada
            case "triage": // Vista de triage
                return RECEPCIONISTA.equals(rol); // Solo la ve recepcionista
            case "atender": // Vista de atención médica (lista de espera para el doctor)
            case "consultorio": // Vista del consultorio
            case "historial": // Vista del historial
                return DOCTOR.equals(rol); // Solo las ve el doctor
            case "farmacia": // Vista de farmacia
            case "admin": // Vista de administración (inventario)
                return FARMACIA.equals(rol); // Solo las ve farmacia
            default: // Cualquier otra vista
                return false; // No tiene permiso
        }
    }

    /** ¿El rol puede usar la ruta (servlet o JSP abierto directamente)? null si la ruta no está restringida. */
    public static Boolean puedeUsarRuta(String rol, String ruta) { // Revisa si el rol puede usar una ruta (servlet o JSP)
        String vista = vistaDeRuta(ruta); // Busca a qué vista pertenece la ruta
        return vista == null ? null : puedeVerVista(rol, vista); // Si la ruta no es de ninguna vista no se restringe; si no, revisa el permiso
    }

    /** Vista que se abre al entrar. */
    public static String vistaInicial(String rol) { // Vista que se abre al iniciar sesión
        if (DOCTOR.equals(rol)) return "consultorio"; // El doctor empieza en el consultorio
        if (FARMACIA.equals(rol)) return "farmacia"; // Farmacia empieza en farmacia
        return "triage"; // La recepcionista empieza en triage
    }

    private static String vistaDeRuta(String ruta) { // Traduce una ruta a su vista
        switch (ruta) { // Evalúa la ruta solicitada
            case "/triage": // Servlet de triage
            case "/Triage.jsp": // JSP de triage
                return "triage"; // Pertenecen a la vista triage
            case "/atender": // Servlet de atender (doctor)
            case "/doctorAtender.jsp": // JSP de atender (doctor)
                return "atender"; // Pertenecen a la vista atender
            case "/consultorio": // Servlet del consultorio
            case "/Consultorio_Medico.jsp": // JSP del consultorio
                return "consultorio"; // Pertenecen a la vista consultorio
            case "/historial": // Servlet del historial
            case "/Historial.jsp": // JSP del historial
                return "historial"; // Pertenecen a la vista historial
            case "/farmacia": // Servlet de farmacia
            case "/Farmacia.jsp": // JSP de farmacia
                return "farmacia"; // Pertenecen a la vista farmacia
            case "/medicamento": // Servlet del catálogo de medicamentos
            case "/Administracion.jsp": // JSP de administración
                return "admin"; // Pertenecen a la vista admin
            default: // Cualquier otra ruta
                return null; // No pertenece a ninguna vista
        }
    }
}
