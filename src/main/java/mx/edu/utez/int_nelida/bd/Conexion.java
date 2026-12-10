package mx.edu.utez.int_nelida.bd; // Paquete de las clases de acceso a la base de datos

import java.sql.Connection; // Representa una conexión abierta con MySQL
import java.sql.DriverManager; // Clase de Java que abre conexiones JDBC
import java.sql.SQLException; // Error que lanza JDBC cuando falla la base de datos

/**
 * Abre conexiones a la base de datos MySQL "sigouam".
 *
 * Los datos de conexión se leen de variables de entorno (o propiedades -D de Java):
 *   DB_URL       URL JDBC completa
 *   DB_USER      usuario de MySQL
 *   DB_PASSWORD  contraseña de MySQL
 * Si no existen, se usan los valores de XAMPP local (root sin contraseña).
 */
public final class Conexion { // Clase utilitaria que entrega conexiones a la BD

    private static final String URL = leer("DB_URL", // URL de la BD: se lee de DB_URL o usa la local
            "jdbc:mysql://localhost:3306/sigouam?useSSL=false&allowPublicKeyRetrieval=true" // Valor por defecto: MySQL local, base sigouam, sin SSL
                    + "&serverTimezone=America/Mexico_City&characterEncoding=UTF-8"); // Zona horaria de México y acentos en UTF-8
    private static final String USUARIO = leer("DB_USER", "root"); // Usuario de MySQL: DB_USER o root
    private static final String CONTRASENA = leer("DB_PASSWORD", ""); // Contraseña de MySQL: DB_PASSWORD o vacía (XAMPP)

    static { // Bloque que se ejecuta una sola vez al cargar la clase
        try { // Intenta cargar el driver
            Class.forName("com.mysql.cj.jdbc.Driver"); // Registra el driver de MySQL (en Tomcat hay que hacerlo a mano)
        } catch (ClassNotFoundException e) { // Si el driver no está en el proyecto
            throw new IllegalStateException("No se encontró el driver de MySQL (mysql-connector-j).", e); // Detiene la app con un mensaje claro
        }
    }

    private Conexion() {} // Constructor privado: no se crean objetos de esta clase

    /** Abre una conexión nueva. Quien la pide la debe cerrar (try-with-resources). */
    public static Connection obtener() throws SQLException { // Método que abre una conexión nueva
        return DriverManager.getConnection(URL, USUARIO, CONTRASENA); // Conecta con la URL, usuario y contraseña configurados
    }

    private static String leer(String clave, String porDefecto) { // Lee una configuración con valor por defecto
        String valor = System.getenv(clave); // Primero busca la variable de entorno
        if (valor == null || valor.isEmpty()) valor = System.getProperty(clave); // Si no existe, busca la propiedad de Java (-D)
        return (valor == null || valor.isEmpty()) ? porDefecto : valor; // Devuelve el valor encontrado o el valor por defecto
    }
}
