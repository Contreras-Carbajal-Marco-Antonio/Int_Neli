package mx.edu.utez.int_nelida; // Paquete principal de la aplicación

import com.mysql.cj.jdbc.AbandonedConnectionCleanupThread; // Hilo interno del driver de MySQL
import jakarta.servlet.ServletContextEvent; // Evento que se dispara al iniciar/terminar la aplicación
import jakarta.servlet.ServletContextListener; // Interfaz para escuchar el ciclo de vida de la aplicación
import jakarta.servlet.annotation.WebListener; // Anotación para registrar el listener automáticamente
import mx.edu.utez.int_nelida.bd.Conexion; // Pool de conexiones a MySQL

@WebListener // Registra esta clase como listener de la aplicación
public class SigouamContextListener implements ServletContextListener { // Se ejecuta cuando arranca y se detiene el servidor
    @Override // Implementa el método de la interfaz
    public void contextInitialized(ServletContextEvent sce) { // Se llama una vez al iniciar la aplicación
        SigouamStore.inicializar(sce.getServletContext()); // Crea el candado compartido
    }

    @Override // Implementa el método de la interfaz
    public void contextDestroyed(ServletContextEvent sce) { // Se llama al detener o recargar la aplicación
        Conexion.cerrar(); // Cierra las conexiones del pool
        AbandonedConnectionCleanupThread.checkedShutdown(); // Detiene el hilo del driver (evita avisos de fuga de memoria en Tomcat)
    }
}
