package mx.edu.utez.int_nelida.bd; // Paquete de las clases de acceso a la base de datos

import mx.edu.utez.int_nelida.Adicionales.AccionClinica; // Medicamento recetado
import mx.edu.utez.int_nelida.Adicionales.Lista; // Lista enlazada propia
import mx.edu.utez.int_nelida.Adicionales.Receta; // Modelo de la receta

import java.sql.Connection; // Conexión abierta con la BD
import java.sql.PreparedStatement; // Consulta SQL con parámetros (evita inyección SQL)
import java.sql.ResultSet; // Resultados de una consulta
import java.sql.SQLException; // Error de base de datos
import java.time.LocalDateTime; // Fecha y hora
import java.util.ArrayList; // Lista dinámica de Java
import java.util.List; // Interfaz de lista
import java.util.Map; // Interfaz de mapa

/** Consultas a la tabla recetas. */
public final class RecetaDao { // Clase que lee y guarda recetas

    private RecetaDao() {} // Constructor privado: solo métodos estáticos

    /** Recetas pendientes en orden de emisión (la primera es la siguiente a despachar). */
    public static List<Receta> listarPendientes() throws SQLException { // Devuelve la cola de farmacia
        String sql = "SELECT r.id_receta, r.id_consulta, r.consultorio, r.estado, r.hora_emision, " // Datos de la receta
                + "p.id_paciente, p.nombre_o_curp, p.edad " // Datos del paciente que se muestran
                + "FROM recetas r JOIN pacientes p ON p.id_paciente = r.id_paciente " // Receta + paciente
                + "WHERE r.estado = 'pendiente' ORDER BY r.hora_emision, r.id_receta"; // Pendientes, de la más antigua a la más nueva
        List<Receta> lista = new ArrayList<>(); // Lista donde se guardan
        List<Integer> consultas = new ArrayList<>(); // Consultas de origen (para buscar sus medicamentos)
        try (Connection con = Conexion.obtener()) { // Toma una conexión del pool
            try (PreparedStatement ps = con.prepareStatement(sql); // Prepara la consulta
                 ResultSet rs = ps.executeQuery()) { // La ejecuta
                while (rs.next()) { // Recorre cada fila
                    Receta r = new Receta(); // Receta vacía
                    r.setId(rs.getInt("id_receta")); // Id en la BD
                    r.setFolio("RX-" + rs.getInt("id_receta")); // Folio que se muestra
                    r.setPacienteId(rs.getInt("id_paciente")); // Id del paciente
                    r.setPacienteNombre(rs.getString("nombre_o_curp")); // Nombre del paciente
                    r.setPacienteEdad(rs.getInt("edad")); // Edad del paciente
                    r.setConsultorio(rs.getString("consultorio")); // Consultorio que la emitió
                    r.setEstado(rs.getString("estado")); // pendiente
                    r.setHoraEmision(rs.getObject("hora_emision", LocalDateTime.class)); // Hora de emisión
                    r.setIdConsulta(rs.getInt("id_consulta")); // Consulta de origen
                    lista.add(r); // La guarda
                    consultas.add(r.getIdConsulta()); // Guarda su consulta
                }
            }
            Map<Integer, Lista<AccionClinica>> items = ConsultaDao.accionesDe(con, consultas, true); // Medicamentos de todas las recetas
            for (Receta r : lista) { // Recorre las recetas
                Lista<AccionClinica> suyos = items.get(r.getIdConsulta()); // Medicamentos de su consulta
                if (suyos != null) r.setItems(suyos); // Los pone en la receta
            }
        }
        return lista; // Devuelve la cola de farmacia
    }

    /**
     * Marca la receta como despachada y descuenta del inventario, todo junto.
     * cantidades: id de medicamento -> unidades a descontar.
     * Devuelve null si salió bien, o el mensaje de error (en ese caso no se cambia nada).
     */
    public static String despachar(Receta receta, Map<Integer, Integer> cantidades, Map<Integer, String> nombres) throws SQLException { // Despacha una receta
        try (Connection con = Conexion.obtener()) { // Toma una conexión del pool
            con.setAutoCommit(false); // Inicia una transacción: o se hace todo o nada
            try { // Intenta todos los cambios
                try (PreparedStatement ps = con.prepareStatement( // Cambia el estado de la receta
                        "UPDATE recetas SET estado = 'despachada', hora_despacho = ? WHERE id_receta = ? AND estado = 'pendiente'")) { // Solo si sigue pendiente
                    ps.setObject(1, LocalDateTime.now()); // Hora de despacho
                    ps.setInt(2, receta.getId()); // Id de la receta
                    if (ps.executeUpdate() != 1) { // Si otra computadora ya la despachó
                        con.rollback(); // Deshace la transacción
                        return "La receta " + receta.getFolio() + " ya fue despachada. Actualiza la página."; // Avisa
                    }
                }
                try (PreparedStatement ps = con.prepareStatement( // Descuenta existencias
                        "UPDATE medicamentos SET cantidad = cantidad - ? WHERE id_medicamento = ? AND activo = 1 AND cantidad >= ?")) { // Solo si alcanza
                    for (Map.Entry<Integer, Integer> e : cantidades.entrySet()) { // Recorre cada medicamento
                        ps.setInt(1, e.getValue()); // Unidades a descontar
                        ps.setInt(2, e.getKey()); // Id del medicamento
                        ps.setInt(3, e.getValue()); // Debe haber al menos esas unidades
                        if (ps.executeUpdate() != 1) { // Si ya no alcanzaba (otra computadora despachó antes)
                            con.rollback(); // Deshace todo
                            return "No hay suficientes existencias de " + nombres.get(e.getKey()) + " para despachar la receta."; // Avisa
                        }
                    }
                }
                con.commit(); // Guarda todos los cambios
                receta.setEstado("despachada"); // Actualiza también el objeto
                return null; // Sin error
            } catch (SQLException e) { // Si algo falló
                con.rollback(); // Deshace todo
                throw e; // Lo pasa a quien llamó
            } finally { // Siempre
                con.setAutoCommit(true); // Regresa la conexión a su modo normal antes de devolverla al pool
            }
        }
    }
}
