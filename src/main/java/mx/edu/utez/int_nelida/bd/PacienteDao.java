package mx.edu.utez.int_nelida.bd; // Paquete de las clases de acceso a la base de datos

import mx.edu.utez.int_nelida.Adicionales.Paciente; // Modelo del paciente

import java.sql.Connection; // Conexión abierta con la BD
import java.sql.PreparedStatement; // Consulta SQL con parámetros (evita inyección SQL)
import java.sql.ResultSet; // Resultados de una consulta
import java.sql.SQLException; // Error de base de datos
import java.sql.SQLIntegrityConstraintViolationException; // Error cuando se rompe una regla UNIQUE
import java.sql.Statement; // Para pedir el id generado por AUTO_INCREMENT
import java.time.LocalDateTime; // Fecha y hora
import java.util.ArrayList; // Lista dinámica de Java
import java.util.List; // Interfaz de lista

/** Consultas a la tabla pacientes. */
public final class PacienteDao { // Clase que lee y guarda pacientes

    /** Columnas que se leen siempre que se arma un Paciente. */
    static final String COLUMNAS = "p.id_paciente, p.nombre_o_curp, p.edad, p.genero, p.motivo, p.prioridad, " // Datos del paciente
            + "p.alergias, p.consultorio, p.hora_llegada"; // Resto de los datos

    private PacienteDao() {} // Constructor privado: solo métodos estáticos

    /** Pacientes en espera, en orden de llegada (la ColaPrioridad los acomoda por prioridad). */
    public static List<Paciente> listarEnEspera() throws SQLException { // Devuelve los pacientes de la cola de triage
        String sql = "SELECT " + COLUMNAS + " FROM pacientes p WHERE p.estado = 'espera' ORDER BY p.hora_llegada, p.id_paciente"; // Los que esperan, del primero que llegó al último
        List<Paciente> lista = new ArrayList<>(); // Lista donde se guardan
        try (Connection con = Conexion.obtener(); // Toma una conexión del pool
             PreparedStatement ps = con.prepareStatement(sql); // Prepara la consulta
             ResultSet rs = ps.executeQuery()) { // La ejecuta
            while (rs.next()) lista.add(leer(rs)); // Convierte cada fila en Paciente
        }
        return lista; // Devuelve los pacientes
    }

    /** Paciente que está en el consultorio, o null si no hay ninguno. */
    public static Paciente buscarEnAtencion() throws SQLException { // Devuelve el paciente en atención
        String sql = "SELECT " + COLUMNAS + " FROM pacientes p WHERE p.estado = 'en_atencion'"; // Solo puede haber uno (regla UNIQUE)
        try (Connection con = Conexion.obtener(); // Toma una conexión del pool
             PreparedStatement ps = con.prepareStatement(sql); // Prepara la consulta
             ResultSet rs = ps.executeQuery()) { // La ejecuta
            return rs.next() ? leer(rs) : null; // Devuelve el paciente o null
        }
    }

    /** Registra un paciente nuevo en espera y le asigna el id generado por la BD. */
    public static void insertar(Paciente p) throws SQLException { // Guarda un paciente nuevo
        String sql = "INSERT INTO pacientes (nombre_o_curp, edad, genero, motivo, prioridad, alergias, hora_llegada) " // Columnas a llenar
                + "VALUES (?, ?, ?, ?, ?, ?, ?)"; // Valores como parámetros
        try (Connection con = Conexion.obtener(); // Toma una conexión del pool
             PreparedStatement ps = con.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) { // Pide el id generado
            ps.setString(1, p.getNombre_o_curp()); // Nombre o CURP
            ps.setInt(2, p.getEdad()); // Edad
            ps.setString(3, p.getGenero()); // Género
            ps.setString(4, p.getMotivo()); // Motivo de la visita
            ps.setInt(5, p.getPrioridad()); // Prioridad 1, 2 o 3
            ps.setString(6, p.getAlergias() != null ? p.getAlergias() : "No referidas"); // Alergias
            ps.setObject(7, p.getHoraLlegada() != null ? p.getHoraLlegada() : LocalDateTime.now()); // Hora de llegada
            ps.executeUpdate(); // Ejecuta el INSERT
            try (ResultSet llaves = ps.getGeneratedKeys()) { // Lee el id generado
                if (llaves.next()) p.setId(llaves.getInt(1)); // Lo pone en el objeto
            }
        }
    }

    /** Cambia los datos de un paciente que sigue en espera. Devuelve false si ya no está en espera. */
    public static boolean actualizarEnEspera(Paciente p) throws SQLException { // Guarda los cambios de un paciente
        String sql = "UPDATE pacientes SET nombre_o_curp = ?, edad = ?, genero = ?, motivo = ?, prioridad = ? " // Datos editables
                + "WHERE id_paciente = ? AND estado = 'espera'"; // Solo si sigue en la cola
        try (Connection con = Conexion.obtener(); // Toma una conexión del pool
             PreparedStatement ps = con.prepareStatement(sql)) { // Prepara la consulta
            ps.setString(1, p.getNombre_o_curp()); // Nombre o CURP
            ps.setInt(2, p.getEdad()); // Edad
            ps.setString(3, p.getGenero()); // Género
            ps.setString(4, p.getMotivo()); // Motivo
            ps.setInt(5, p.getPrioridad()); // Prioridad
            ps.setInt(6, p.getId()); // Id del paciente
            return ps.executeUpdate() == 1; // true si se cambió una fila
        }
    }

    /** Quita de la cola a un paciente en espera. Devuelve false si ya no estaba. */
    public static boolean eliminarEnEspera(int id) throws SQLException { // Borra un paciente de la cola
        String sql = "DELETE FROM pacientes WHERE id_paciente = ? AND estado = 'espera'"; // Solo los que no han pasado a consulta
        try (Connection con = Conexion.obtener(); // Toma una conexión del pool
             PreparedStatement ps = con.prepareStatement(sql)) { // Prepara la consulta
            ps.setInt(1, id); // Id del paciente
            return ps.executeUpdate() == 1; // true si se borró
        }
    }

    /**
     * Pasa un paciente de la cola al consultorio y abre su consulta (borrador), todo junto.
     * Devuelve null si salió bien, o el mensaje de error.
     */
    public static String llamar(Paciente p, String consultorio) throws SQLException { // Llama al paciente a consulta
        try (Connection con = Conexion.obtener()) { // Toma una conexión del pool
            con.setAutoCommit(false); // Inicia una transacción: o se hace todo o nada
            try { // Intenta los dos cambios
                try (PreparedStatement ps = con.prepareStatement( // Cambia el estado del paciente
                        "UPDATE pacientes SET estado = 'en_atencion', consultorio = ? WHERE id_paciente = ? AND estado = 'espera'")) { // Solo si sigue esperando
                    ps.setString(1, consultorio); // Consultorio asignado
                    ps.setInt(2, p.getId()); // Id del paciente
                    if (ps.executeUpdate() != 1) { // Si otra computadora ya lo llamó o lo borró
                        con.rollback(); // Deshace la transacción
                        return "El paciente ya no está en la cola. Actualiza la página."; // Avisa
                    }
                }
                try (PreparedStatement ps = con.prepareStatement( // Abre la consulta en curso
                        "INSERT INTO consultas (id_paciente, hora_inicio) VALUES (?, ?)")) { // Nace como borrador
                    ps.setInt(1, p.getId()); // Paciente de la consulta
                    ps.setObject(2, LocalDateTime.now()); // Hora de inicio
                    ps.executeUpdate(); // Ejecuta el INSERT
                }
                con.commit(); // Guarda los dos cambios
                p.setConsultorio(consultorio); // Actualiza también el objeto
                return null; // Sin error
            } catch (SQLIntegrityConstraintViolationException e) { // La BD no deja dos pacientes en atención
                con.rollback(); // Deshace la transacción
                return "Ya hay un paciente en atención en el consultorio médico. Debes finalizar su atención antes de llamar al siguiente paciente."; // Mismo aviso que antes
            } catch (SQLException e) { // Cualquier otro error
                con.rollback(); // Deshace la transacción
                throw e; // Lo pasa a quien llamó
            } finally { // Siempre
                con.setAutoCommit(true); // Regresa la conexión a su modo normal antes de devolverla al pool
            }
        }
    }

    /** Convierte la fila actual del ResultSet en un Paciente. */
    static Paciente leer(ResultSet rs) throws SQLException { // Arma un Paciente con las columnas de COLUMNAS
        Paciente p = new Paciente(rs.getInt("id_paciente"), rs.getString("nombre_o_curp"), rs.getInt("edad"), // Id, nombre y edad
                rs.getString("genero"), rs.getString("motivo"), rs.getInt("prioridad")); // Género, motivo y prioridad
        p.setAlergias(rs.getString("alergias")); // Alergias
        p.setConsultorio(rs.getString("consultorio")); // Consultorio (null si no ha pasado)
        p.setHoraLlegada(rs.getObject("hora_llegada", LocalDateTime.class)); // Hora real de llegada
        return p; // Devuelve el paciente
    }
}
