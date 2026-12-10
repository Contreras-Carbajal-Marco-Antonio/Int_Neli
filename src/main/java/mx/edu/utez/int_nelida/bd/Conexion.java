package mx.edu.utez.int_nelida.bd; // Paquete de las clases de acceso a la base de datos

import com.zaxxer.hikari.HikariConfig; // Configuración del pool de conexiones
import com.zaxxer.hikari.HikariDataSource; // Pool de conexiones (reutiliza conexiones abiertas)

import java.io.IOException; // Error al leer el archivo de configuración
import java.io.InputStream; // Flujo para leer db.properties
import java.io.InputStreamReader; // Convierte el flujo a texto
import java.nio.charset.StandardCharsets; // Lee el archivo en UTF-8 (acentos en contraseñas)
import java.sql.Connection; // Representa una conexión abierta con MySQL
import java.sql.SQLException; // Error que lanza JDBC cuando falla la base de datos
import java.util.Properties; // Mapa llave=valor que se carga desde db.properties

/**
 * Entrega conexiones a la base de datos MySQL de SIGOUAM.
 *
 * Usa un pool (HikariCP): las conexiones se abren una vez y se reutilizan.
 * Quien pide una conexión la cierra con try-with-resources; al "cerrarla" regresa al pool.
 *
 * Los datos de conexión (URL, usuario y contraseña) se buscan en este orden;
 * gana el primero que tenga valor:
 *   1. Variables de entorno DB_URL, DB_USER, DB_PASSWORD (así funciona el servidor con su .env)
 *   2. Propiedades de Java -DDB_URL=... -DDB_USER=... -DDB_PASSWORD=...
 *   3. Archivo src/main/resources/db.properties (db.url, db.user, db.password)
 *      Cada computadora tiene el suyo; NO se sube a git. Se crea con configurar-pc.ps1.
 *   4. Valores de XAMPP local: localhost:3306, base sigouam, root sin contraseña.
 */
public final class Conexion { // Clase utilitaria que entrega conexiones a la BD

    private static final String ARCHIVO = "db.properties"; // Nombre del archivo de configuración en el classpath
    private static final String URL_POR_DEFECTO = // URL que se usa si nadie configuró otra
            "jdbc:mysql://localhost:3306/sigouam?useSSL=false&allowPublicKeyRetrieval=true" // MySQL local, base sigouam, sin SSL
                    + "&serverTimezone=America/Mexico_City&characterEncoding=UTF-8"; // Zona horaria de México y acentos en UTF-8

    private static final Properties ARCHIVO_PROPS = cargarArchivo(); // Contenido de db.properties (vacío si no existe)
    private static final String URL = leer("DB_URL", "db.url", URL_POR_DEFECTO); // URL JDBC de la base de datos
    private static final String USUARIO = leer("DB_USER", "db.user", "root"); // Usuario de MySQL
    private static final String CONTRASENA = leer("DB_PASSWORD", "db.password", ""); // Contraseña de MySQL

    private static HikariDataSource pool; // Pool de conexiones (se crea la primera vez que se pide una conexión)

    private Conexion() {} // Constructor privado: no se crean objetos de esta clase

    /** Entrega una conexión del pool. Quien la pide la debe cerrar (try-with-resources). */
    public static Connection obtener() throws SQLException { // Método que entrega una conexión
        try { // Intenta conectar
            return pool().getConnection(); // Toma una conexión libre del pool (o abre una nueva)
        } catch (SQLException e) { // Si no se pudo conectar
            Throwable causa = e.getCause() != null ? e.getCause() : e; // El pool envuelve el error real de MySQL
            throw new SQLException("No se pudo conectar a " + sinParametros(URL) + " con el usuario '" + USUARIO // Explica a dónde intentó conectar
                    + "'. Revisa que MySQL esté encendido, que exista la base de datos y los datos de " + ARCHIVO // Y qué revisar
                    + ". Detalle: " + causa.getMessage(), e.getSQLState(), e.getErrorCode(), e); // Conserva el error original
        }
    }

    /** Cierra todas las conexiones del pool. Se llama cuando Tomcat detiene la aplicación. */
    public static synchronized void cerrar() { // Libera las conexiones abiertas
        if (pool != null) { // Si el pool llegó a crearse
            pool.close(); // Cierra sus conexiones
            pool = null; // Lo olvida
        }
    }

    private static synchronized HikariDataSource pool() { // Devuelve el pool, creándolo si todavía no existe
        if (pool == null) { // Primera vez que se pide una conexión
            HikariConfig cfg = new HikariConfig(); // Configuración del pool
            cfg.setPoolName("sigouam"); // Nombre que aparece en los logs
            cfg.setDriverClassName("com.mysql.cj.jdbc.Driver"); // Driver de MySQL
            cfg.setJdbcUrl(URL); // URL de la base
            cfg.setUsername(USUARIO); // Usuario
            cfg.setPassword(CONTRASENA); // Contraseña
            cfg.setMaximumPoolSize(5); // Máximo 5 conexiones por computadora (la BD es compartida)
            cfg.setMinimumIdle(1); // Deja al menos una conexión lista
            cfg.setConnectionTimeout(10_000); // Si en 10 s no conecta, se rinde con error
            cfg.setKeepaliveTime(300_000); // Cada 5 min revisa las conexiones libres para que la red no las corte
            cfg.setInitializationFailTimeout(-1); // No falla al crear el pool si MySQL está apagado: lo reintenta al pedir conexión
            pool = new HikariDataSource(cfg); // Crea el pool
        }
        return pool; // Devuelve el pool listo
    }

    /** Busca un valor: variable de entorno, luego propiedad -D, luego db.properties, luego el valor por defecto. */
    private static String leer(String variable, String llaveArchivo, String porDefecto) { // Lee una configuración
        String valor = System.getenv(variable); // 1. Variable de entorno (servidor)
        if (vacio(valor)) valor = System.getProperty(variable); // 2. Propiedad de Java (-D)
        if (vacio(valor)) valor = ARCHIVO_PROPS.getProperty(llaveArchivo); // 3. Archivo db.properties
        if (vacio(valor)) return porDefecto; // 4. Valor por defecto (XAMPP)
        return valor.trim(); // Quita espacios accidentales al inicio o al final
    }

    /** Carga db.properties desde el classpath; si no existe regresa un Properties vacío. */
    private static Properties cargarArchivo() { // Lee el archivo de configuración
        Properties props = new Properties(); // Mapa vacío donde se guardan las llaves
        try (InputStream in = Conexion.class.getClassLoader().getResourceAsStream(ARCHIVO)) { // Busca el archivo dentro del proyecto compilado
            if (in != null) { // Si el archivo existe
                props.load(new InputStreamReader(in, StandardCharsets.UTF_8)); // Lo lee en UTF-8
            }
        } catch (IOException e) { // Si el archivo existe pero no se pudo leer
            throw new IllegalStateException("No se pudo leer " + ARCHIVO, e); // Detiene la app con un mensaje claro
        }
        return props; // Devuelve las llaves leídas (o ninguna)
    }

    private static boolean vacio(String valor) { // Revisa si un texto está vacío
        return valor == null || valor.trim().isEmpty(); // Vacío si es null o solo espacios
    }

    private static String sinParametros(String url) { // Quita los parámetros de la URL para mostrarla en el error
        int i = url.indexOf('?'); // Busca donde empiezan los parámetros
        return i < 0 ? url : url.substring(0, i); // Devuelve solo jdbc:mysql://host:puerto/base
    }
}
