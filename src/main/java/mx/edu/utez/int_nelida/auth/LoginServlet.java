package mx.edu.utez.int_nelida.auth; // Paquete de las clases de inicio de sesión

import jakarta.servlet.ServletException; // Excepción general de servlets
import jakarta.servlet.annotation.WebServlet; // Anotación para mapear el servlet a una URL
import jakarta.servlet.http.HttpServlet; // Clase base de los servlets HTTP
import jakarta.servlet.http.HttpServletRequest; // Petición que llega del navegador
import jakarta.servlet.http.HttpServletResponse; // Respuesta que se envía al navegador
import jakarta.servlet.http.HttpSession; // Sesión del usuario

import java.io.IOException; // Excepción de entrada/salida
import java.sql.SQLException; // Error de base de datos
import java.util.Map; // Interfaz de mapa (llave -> valor)
import java.util.concurrent.ConcurrentHashMap; // Mapa seguro para varios hilos a la vez

/** Inicio de sesión por rol: el usuario elige su rol y escribe la contraseña de ese rol. */
@WebServlet(name = "LoginServlet", urlPatterns = "/login") // Atiende las peticiones a /login
public class LoginServlet extends HttpServlet { // Servlet que inicia la sesión

    private static final int MAX_FALLOS = 5; // Intentos fallidos permitidos antes del bloqueo
    private static final long BLOQUEO_MS = 5 * 60 * 1000L; // Duración del bloqueo: 5 minutos en milisegundos
    private static final int MINUTOS_SESION = 30; // Minutos de inactividad antes de cerrar la sesión

    /** Intentos fallidos por IP y rol: [fallos, bloqueadoHastaMillis]. */
    private static final Map<String, long[]> INTENTOS = new ConcurrentHashMap<>(); // Mapa de intentos fallidos por IP y rol

    @Override // Sobrescribe el método de HttpServlet
    protected void doGet(HttpServletRequest request, HttpServletResponse response) throws IOException { // Si abren /login escribiendo la URL (GET)
        response.sendRedirect(request.getContextPath() + "/login.jsp"); // Los manda a la página del login
    }

    @Override // Sobrescribe el método de HttpServlet
    protected void doPost(HttpServletRequest request, HttpServletResponse response) // Recibe el formulario del login (POST)
            throws ServletException, IOException { // Puede lanzar estas excepciones
        request.setCharacterEncoding("UTF-8"); // Lee los parámetros con acentos correctamente
        String rolElegido = trim(request.getParameter("rol")); // Rol elegido en la lista
        String contrasena = request.getParameter("contrasena"); // Contraseña escrita
        // Se bloquea por IP + rol: en un hospital varias PCs comparten IP
        String clave = request.getRemoteAddr() + "|" + rolElegido; // Llave del bloqueo: IP + rol

        String error = null; // Mensaje de error (null si todo sale bien)
        Rol rol = null; // Rol autenticado (null si falla)

        if (estaBloqueada(clave)) { // Si esa IP y rol están bloqueados
            error = "Demasiados intentos fallidos. Espera 5 minutos e inténtalo de nuevo."; // Avisa que debe esperar
        } else if (rolElegido.isEmpty() || contrasena == null || contrasena.isEmpty()) { // Si falta el rol o la contraseña
            error = "Elige tu rol y escribe la contraseña."; // Pide llenar ambos campos
        } else { // Si los datos están completos
            try { // Intenta autenticar
                rol = RolDao.autenticar(rolElegido, contrasena); // Busca el rol y revisa la contraseña en la BD
                if (rol == null) { // Si no coinciden
                    registrarFallo(clave); // Suma un intento fallido
                    error = "Rol o contraseña incorrectos."; // Mensaje de datos incorrectos
                }
            } catch (SQLException e) { // Si falla la conexión a la BD
                log("Error de base de datos al iniciar sesión", e); // Guarda el error en el log de Tomcat
                error = "No se pudo conectar con la base de datos. Inténtalo más tarde."; // Mensaje de BD no disponible
            }
        }

        if (error != null) { // Si hubo algún error
            HttpSession sesion = request.getSession(); // Obtiene (o crea) la sesión
            sesion.setAttribute("errorLogin", error); // Guarda el mensaje de error para mostrarlo en el login
            sesion.setAttribute("rolElegido", rolElegido); // Guarda el rol elegido para dejarlo seleccionado
            response.sendRedirect(request.getContextPath() + "/login.jsp"); // Regresa al login
            return; // Termina aquí
        }

        INTENTOS.remove(clave); // Login correcto: borra los intentos fallidos

        // Sesión nueva al entrar (evita reutilizar un id de sesión anterior)
        HttpSession anterior = request.getSession(false); // Obtiene la sesión anterior si existe
        if (anterior != null) anterior.invalidate(); // La destruye
        HttpSession sesion = request.getSession(true); // Crea una sesión nueva
        sesion.setMaxInactiveInterval(MINUTOS_SESION * 60); // Cierra la sesión tras 30 minutos sin actividad
        sesion.setAttribute(Permisos.SESION_ROL, rol); // Guarda el rol en la sesión

        response.sendRedirect(request.getContextPath() + "/index.jsp?vista=" // Manda al usuario al sistema
                + Permisos.vistaInicial(rol.getNombre())); // En la vista inicial de su rol
    }

    private static boolean estaBloqueada(String clave) { // Revisa si la llave está bloqueada
        long[] datos = INTENTOS.get(clave); // Busca sus intentos
        if (datos == null) return false; // Sin intentos no está bloqueada
        if (datos[1] > System.currentTimeMillis()) return true; // Si el bloqueo aún no vence, está bloqueada
        if (datos[1] != 0) INTENTOS.remove(clave); // ya pasó el bloqueo
        return false; // No está bloqueada
    }

    private static void registrarFallo(String clave) { // Suma un intento fallido
        if (INTENTOS.size() > 10_000) INTENTOS.clear(); // evita que el mapa crezca sin límite
        long[] datos = INTENTOS.computeIfAbsent(clave, k -> new long[2]); // Obtiene sus datos o crea [fallos=0, bloqueo=0]
        synchronized (datos) { // Evita que dos peticiones lo cambien al mismo tiempo
            datos[0]++; // Suma un fallo
            if (datos[0] >= MAX_FALLOS) { // Si ya llegó al máximo
                datos[0] = 0; // Reinicia el contador
                datos[1] = System.currentTimeMillis() + BLOQUEO_MS; // Bloquea durante 5 minutos
            }
        }
    }

    private static String trim(String v) { // Quita espacios de un texto
        return v == null ? "" : v.trim(); // Si es null regresa vacío; si no, sin espacios en los extremos
    }
}
