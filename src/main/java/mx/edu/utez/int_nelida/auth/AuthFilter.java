package mx.edu.utez.int_nelida.auth; // Paquete de las clases de inicio de sesión

import jakarta.servlet.Filter; // Interfaz de los filtros
import jakarta.servlet.FilterChain; // Cadena de filtros y servlets que siguen
import jakarta.servlet.ServletException; // Excepción general de servlets
import jakarta.servlet.ServletRequest; // Petición genérica
import jakarta.servlet.ServletResponse; // Respuesta genérica
import jakarta.servlet.annotation.WebFilter; // Anotación para registrar el filtro
import jakarta.servlet.http.HttpServletRequest; // Petición HTTP
import jakarta.servlet.http.HttpServletResponse; // Respuesta HTTP
import jakarta.servlet.http.HttpSession; // Sesión del usuario
import mx.edu.utez.int_nelida.SigouamStore; // Utilidades del sistema (JSON y AJAX)

import java.io.IOException; // Excepción de entrada/salida

/**
 * Protege todo el sistema: sin sesión manda al login, y con sesión
 * revisa que el rol tenga permiso sobre la ruta que pide.
 */
@WebFilter(filterName = "AuthFilter", urlPatterns = "/*") // Filtra todas las rutas de la aplicación
public class AuthFilter implements Filter { // Filtro que revisa sesión y permisos

    @Override // Implementa el método de Filter
    public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain) // Se ejecuta antes de cada petición
            throws IOException, ServletException { // Puede lanzar estas excepciones
        HttpServletRequest req = (HttpServletRequest) request; // Convierte la petición a HTTP
        HttpServletResponse resp = (HttpServletResponse) response; // Convierte la respuesta a HTTP
        String ruta = req.getServletPath(); // Ruta pedida (ej. /triage o /index.jsp)

        if (esPublica(ruta)) { // Si es una ruta pública
            chain.doFilter(request, response); // La deja pasar sin revisar nada
            return; // Termina el filtro
        }

        HttpSession sesion = req.getSession(false); // Obtiene la sesión sin crear una nueva
        Rol rol = sesion == null ? null : (Rol) sesion.getAttribute(Permisos.SESION_ROL); // Lee el rol guardado en la sesión (o null)

        if (rol == null) { // Si no hay sesión iniciada
            if (SigouamStore.esAjax(req)) { // Si la petición es AJAX
                SigouamStore.responderJson(resp, HttpServletResponse.SC_UNAUTHORIZED, false, // Responde 401 en JSON
                        "Tu sesión terminó. Vuelve a iniciar sesión."); // Mensaje que verá el usuario
            } else { // Si es una página normal
                resp.sendRedirect(req.getContextPath() + "/login.jsp"); // Lo manda al login
            }
            return; // No deja pasar la petición
        }

        if (Boolean.FALSE.equals(Permisos.puedeUsarRuta(rol.getNombre(), ruta))) { // Si el rol no tiene permiso para esta ruta
            if (SigouamStore.esAjax(req)) { // Si la petición es AJAX
                SigouamStore.responderJson(resp, HttpServletResponse.SC_FORBIDDEN, false, // Responde 403 en JSON
                        "Tu rol (" + rol.getEtiqueta() + ") no tiene permiso para esta acción."); // Mensaje con el rol del usuario
            } else { // Si es una página normal
                resp.sendRedirect(req.getContextPath() + "/index.jsp"); // Lo manda a su vista inicial
            }
            return; // No deja pasar la petición
        }

        // Las páginas con datos de pacientes no se guardan en caché del navegador
        resp.setHeader("Cache-Control", "no-store"); // Pide al navegador no guardar la página en caché
        chain.doFilter(request, response); // Deja pasar la petición al servlet o JSP
    }

    private static boolean esPublica(String ruta) { // Indica si la ruta se puede usar sin sesión
        return "/login".equals(ruta) // El servlet que recibe el login
                || "/login.jsp".equals(ruta) // La página del login
                || ruta.startsWith("/Css/") // Los estilos
                || ruta.startsWith("/js/") // El JavaScript
                || "/favicon.ico".equals(ruta); // El ícono de la pestaña
    }
}
