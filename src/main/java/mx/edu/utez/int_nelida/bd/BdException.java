package mx.edu.utez.int_nelida.bd; // Paquete de las clases de acceso a la base de datos

/**
 * Error de base de datos que no obliga a escribir "throws SQLException".
 * Lo usan las lecturas que hacen las páginas JSP (colas, pilas e inventario).
 */
public class BdException extends RuntimeException { // Excepción no verificada para errores de MySQL

    public BdException(String mensaje, Throwable causa) { // Crea el error con un mensaje y el error original
        super(mensaje, causa); // Lo pasa a RuntimeException
    }
}
