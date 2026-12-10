package mx.edu.utez.int_nelida.bd; // Paquete de las clases de acceso a la base de datos

import mx.edu.utez.int_nelida.Adicionales.Lista; // Lista enlazada propia
import mx.edu.utez.int_nelida.Adicionales.Medicamento; // Modelo del medicamento

import java.sql.Connection; // Conexión abierta con la BD
import java.sql.Date; // Fecha de SQL (columna DATE)
import java.sql.PreparedStatement; // Consulta SQL con parámetros (evita inyección SQL)
import java.sql.ResultSet; // Resultados de una consulta
import java.sql.SQLException; // Error de base de datos
import java.sql.Statement; // Para pedir el id generado por AUTO_INCREMENT
import java.time.LocalDate; // Fecha sin hora

/** Consultas a la tabla medicamentos (inventario de farmacia). */
public final class MedicamentoDao { // Clase que lee y guarda medicamentos

    private MedicamentoDao() {} // Constructor privado: solo métodos estáticos

    /** Inventario activo ordenado por id (la búsqueda binaria por id depende de ese orden). */
    public static Lista<Medicamento> listarActivos() throws SQLException { // Devuelve el inventario
        String sql = "SELECT id_medicamento, nombre, cantidad, categoria, caducidad FROM medicamentos " // Datos del medicamento
                + "WHERE activo = 1 ORDER BY id_medicamento"; // Solo los no eliminados, por id
        Lista<Medicamento> lista = new Lista<>(); // Lista enlazada donde se guardan
        try (Connection con = Conexion.obtener(); // Toma una conexión del pool
             PreparedStatement ps = con.prepareStatement(sql); // Prepara la consulta
             ResultSet rs = ps.executeQuery()) { // La ejecuta
            while (rs.next()) { // Recorre cada fila
                lista.agregar(new Medicamento(rs.getInt("id_medicamento"), rs.getString("nombre"), // Id y nombre
                        rs.getInt("cantidad"), rs.getString("categoria"), // Existencias y categoría
                        rs.getDate("caducidad").toLocalDate().toString())); // Caducidad como texto AAAA-MM-DD (como antes)
            }
        }
        return lista; // Devuelve el inventario
    }

    /** Agrega un medicamento y le asigna el id generado por la BD. */
    public static void insertar(Medicamento m) throws SQLException { // Guarda un medicamento nuevo
        String sql = "INSERT INTO medicamentos (nombre, cantidad, categoria, caducidad) VALUES (?, ?, ?, ?)"; // Columnas a llenar
        try (Connection con = Conexion.obtener(); // Toma una conexión del pool
             PreparedStatement ps = con.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) { // Pide el id generado
            llenar(ps, m); // Pone nombre, cantidad, categoría y caducidad
            ps.executeUpdate(); // Ejecuta el INSERT
            try (ResultSet llaves = ps.getGeneratedKeys()) { // Lee el id generado
                if (llaves.next()) m.setId(llaves.getInt(1)); // Lo pone en el objeto
            }
        }
    }

    /** Guarda los cambios de un medicamento. Devuelve false si ya no existe. */
    public static boolean actualizar(Medicamento m) throws SQLException { // Actualiza un medicamento
        String sql = "UPDATE medicamentos SET nombre = ?, cantidad = ?, categoria = ?, caducidad = ? " // Datos editables
                + "WHERE id_medicamento = ? AND activo = 1"; // Solo si no fue eliminado
        try (Connection con = Conexion.obtener(); // Toma una conexión del pool
             PreparedStatement ps = con.prepareStatement(sql)) { // Prepara la consulta
            llenar(ps, m); // Pone los 4 datos
            ps.setInt(5, m.getId()); // Id del medicamento
            return ps.executeUpdate() == 1; // true si se cambió
        }
    }

    /** Quita un medicamento del inventario (se marca inactivo para no perder el historial de recetas). */
    public static boolean eliminar(int id) throws SQLException { // Elimina un medicamento del inventario
        String sql = "UPDATE medicamentos SET activo = 0 WHERE id_medicamento = ? AND activo = 1"; // Lo marca como eliminado
        try (Connection con = Conexion.obtener(); // Toma una conexión del pool
             PreparedStatement ps = con.prepareStatement(sql)) { // Prepara la consulta
            ps.setInt(1, id); // Id del medicamento
            return ps.executeUpdate() == 1; // true si se eliminó
        }
    }

    private static void llenar(PreparedStatement ps, Medicamento m) throws SQLException { // Pone los datos comunes en la consulta
        ps.setString(1, m.getNombre()); // Nombre
        ps.setInt(2, m.getCantidad()); // Existencias
        ps.setString(3, m.getCategoria()); // Categoría
        ps.setDate(4, Date.valueOf(LocalDate.parse(m.getCaducidad()))); // Caducidad (ya validada como AAAA-MM-DD)
    }
}
