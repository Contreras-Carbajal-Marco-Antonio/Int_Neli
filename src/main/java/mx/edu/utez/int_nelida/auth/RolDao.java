package mx.edu.utez.int_nelida.auth; // Paquete de las clases de inicio de sesión

import mx.edu.utez.int_nelida.bd.Conexion; // Clase que abre conexiones a MySQL

import java.sql.Connection; // Conexión abierta con la BD
import java.sql.PreparedStatement; // Consulta SQL con parámetros (evita inyección SQL)
import java.sql.ResultSet; // Resultados de una consulta
import java.sql.SQLException; // Error de base de datos
import java.util.ArrayList; // Lista dinámica de Java
import java.util.List; // Interfaz de lista

/** Consultas a la tabla roles. */
public final class RolDao { // Clase que consulta la tabla roles

    /** Hash de relleno: se verifica cuando el rol no existe para que la respuesta tarde lo mismo. */
    private static final String HASH_RELLENO = Contrasenas.generar("relleno-sin-uso"); // Hash falso para que un rol inexistente tarde lo mismo en responder

    private RolDao() {} // Constructor privado: solo métodos estáticos

    /** Roles activos, para llenar la lista del login. */
    public static List<Rol> listarActivos() throws SQLException { // Devuelve los roles activos para el login
        String sql = "SELECT id_rol, nombre, descripcion FROM roles WHERE activo = 1 ORDER BY id_rol"; // Consulta de los roles activos ordenados por id
        List<Rol> roles = new ArrayList<>(); // Lista donde se guardan los roles
        try (Connection con = Conexion.obtener(); // Abre la conexión (se cierra sola al terminar)
             PreparedStatement ps = con.prepareStatement(sql); // Prepara la consulta
             ResultSet rs = ps.executeQuery()) { // Ejecuta la consulta
            while (rs.next()) { // Recorre cada fila del resultado
                roles.add(new Rol(rs.getInt("id_rol"), rs.getString("nombre"), rs.getString("descripcion"))); // Crea un Rol con los datos de la fila y lo agrega
            }
        }
        return roles; // Devuelve la lista de roles
    }

    /** Devuelve el rol si el nombre y la contraseña son correctos; si no, null. */
    public static Rol autenticar(String nombre, String contrasena) throws SQLException { // Revisa el rol y la contraseña escritos en el login
        String sql = "SELECT id_rol, nombre, descripcion, contrasena_hash FROM roles WHERE nombre = ? AND activo = 1"; // Consulta el rol activo con ese nombre
        try (Connection con = Conexion.obtener(); // Abre la conexión (se cierra sola al terminar)
             PreparedStatement ps = con.prepareStatement(sql)) { // Prepara la consulta
            ps.setString(1, nombre); // Pone el nombre del rol en el ?
            try (ResultSet rs = ps.executeQuery()) { // Ejecuta la consulta
                if (!rs.next()) { // Si el rol no existe
                    Contrasenas.verificar(contrasena, HASH_RELLENO); // Calcula un hash de relleno para tardar lo mismo
                    return null; // Login incorrecto
                }
                if (!Contrasenas.verificar(contrasena, rs.getString("contrasena_hash"))) { // Si la contraseña no coincide con el hash guardado
                    return null; // Login incorrecto
                }
                return new Rol(rs.getInt("id_rol"), rs.getString("nombre"), rs.getString("descripcion")); // Login correcto: devuelve el rol
            }
        }
    }
}
