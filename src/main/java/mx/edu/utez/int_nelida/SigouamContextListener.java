package mx.edu.utez.int_nelida; // Paquete principal de la aplicación

import jakarta.servlet.ServletContextEvent; // Evento que se dispara al iniciar/terminar la aplicación
import jakarta.servlet.ServletContextListener; // Interfaz para escuchar el ciclo de vida de la aplicación
import jakarta.servlet.annotation.WebListener; // Anotación para registrar el listener automáticamente

@WebListener // Registra esta clase como listener de la aplicación
public class SigouamContextListener implements ServletContextListener { // Se ejecuta cuando arranca el servidor
    @Override // Implementa el método de la interfaz
    public void contextInitialized(ServletContextEvent sce) { // Se llama una vez al iniciar la aplicación
        SigouamStore.inicializar(sce.getServletContext()); // Crea las colas, pilas y catálogo en memoria
    }
}
