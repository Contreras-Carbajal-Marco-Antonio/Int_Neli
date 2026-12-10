package mx.edu.utez.int_nelida; // Paquete principal de la aplicación

import jakarta.servlet.Filter; // Interfaz de filtro de Jakarta
import jakarta.servlet.FilterChain; // Cadena de filtros y servlets que sigue
import jakarta.servlet.ServletException; // Excepción general de servlets
import jakarta.servlet.ServletRequest; // Petición genérica
import jakarta.servlet.ServletResponse; // Respuesta genérica
import jakarta.servlet.annotation.WebFilter; // Anotación para registrar el filtro

import java.io.IOException; // Excepción de entrada/salida

/**
 * Hace que cada petición empiece y termine sin datos guardados de otra petición:
 * así cada página muestra lo que hay en la BD en ese momento.
 */
@WebFilter("/*") // Se aplica a todas las páginas y servlets
public class CachePeticionFilter implements Filter { // Filtro que limpia los datos leídos

    @Override // Implementa el método de Filter
    public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain) // Se ejecuta en cada petición
            throws IOException, ServletException { // Puede lanzar estas excepciones
        SigouamStore.terminarPeticion(); // Por si el hilo traía datos de otra petición
        try { // Atiende la petición
            chain.doFilter(request, response); // Sigue con el siguiente filtro o servlet
        } finally { // Siempre, aunque haya error
            SigouamStore.terminarPeticion(); // Borra lo leído en esta petición
        }
    }
}
