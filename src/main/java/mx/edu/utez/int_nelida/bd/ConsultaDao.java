package mx.edu.utez.int_nelida.bd; // Paquete de las clases de acceso a la base de datos

import mx.edu.utez.int_nelida.Adicionales.AccionClinica; // Indicación de una consulta
import mx.edu.utez.int_nelida.Adicionales.Consulta; // Modelo de la consulta
import mx.edu.utez.int_nelida.Adicionales.Lista; // Lista enlazada propia
import mx.edu.utez.int_nelida.Adicionales.Paciente; // Modelo del paciente

import java.sql.Connection; // Conexión abierta con la BD
import java.sql.PreparedStatement; // Consulta SQL con parámetros (evita inyección SQL)
import java.sql.ResultSet; // Resultados de una consulta
import java.sql.SQLException; // Error de base de datos
import java.sql.SQLIntegrityConstraintViolationException; // Error cuando se rompe una regla UNIQUE
import java.sql.Statement; // Para pedir el id generado por AUTO_INCREMENT
import java.time.LocalDate; // Fecha sin hora
import java.time.LocalDateTime; // Fecha y hora
import java.util.ArrayList; // Lista dinámica de Java
import java.util.HashMap; // Mapa llave -> valor
import java.util.List; // Interfaz de lista
import java.util.Map; // Interfaz de mapa

/** Consultas a las tablas consultas y acciones_clinicas. */
public final class ConsultaDao { // Clase que lee y guarda consultas médicas

    private static final String COLUMNAS = "c.id_consulta, c.sintomas, c.signos_vitales, c.antecedentes, " // Datos clínicos
            + "c.observaciones, c.impresion_diagnostica, c.hora_inicio, c.hora_fin, " + PacienteDao.COLUMNAS; // Horas y datos del paciente

    private ConsultaDao() {} // Constructor privado: solo métodos estáticos

    /** Consulta en curso (con su paciente y sus indicaciones), o null si no hay. */
    public static Consulta buscarBorrador() throws SQLException { // Devuelve la consulta que se está llenando
        String sql = "SELECT " + COLUMNAS + " FROM consultas c JOIN pacientes p ON p.id_paciente = c.id_paciente " // Consulta + paciente
                + "WHERE c.estado = 'borrador'"; // Solo puede haber una (regla UNIQUE)
        try (Connection con = Conexion.obtener(); // Toma una conexión del pool
             PreparedStatement ps = con.prepareStatement(sql); // Prepara la consulta
             ResultSet rs = ps.executeQuery()) { // La ejecuta
            if (!rs.next()) return null; // No hay consulta en curso
            Consulta c = leer(rs); // Arma la consulta
            List<Integer> ids = new ArrayList<>(); // Ids para buscar sus indicaciones
            ids.add(c.getId()); // Solo esta consulta
            Lista<AccionClinica> acciones = accionesDe(con, ids, false).get(c.getId()); // Sus indicaciones en orden
            if (acciones != null) c.setAcciones(acciones); // Las pone en la consulta
            return c; // Devuelve la consulta
        }
    }

    /** Abre una consulta en curso para el paciente (solo si no existe ya). */
    public static void crearBorrador(Paciente p) throws SQLException { // Crea el borrador de consulta
        try (Connection con = Conexion.obtener(); // Toma una conexión del pool
             PreparedStatement ps = con.prepareStatement("INSERT INTO consultas (id_paciente, hora_inicio) VALUES (?, ?)")) { // Nace como borrador
            ps.setInt(1, p.getId()); // Paciente de la consulta
            ps.setObject(2, LocalDateTime.now()); // Hora de inicio
            ps.executeUpdate(); // Ejecuta el INSERT
        } catch (SQLIntegrityConstraintViolationException yaExiste) { // Otra computadora ya lo creó
            // No pasa nada: ya hay un borrador y es el que se va a usar
        }
    }

    /** Guarda los campos clínicos escritos. Un valor null deja el campo como estaba. */
    public static void actualizarCampos(int idConsulta, String sintomas, String signos, // Datos clínicos (null = no cambiar)
                                        String antecedentes, String observaciones) throws SQLException { // Más datos clínicos
        String sql = "UPDATE consultas SET sintomas = COALESCE(?, sintomas), signos_vitales = COALESCE(?, signos_vitales), " // Si llega null se queda el valor anterior
                + "antecedentes = COALESCE(?, antecedentes), observaciones = COALESCE(?, observaciones) " // Igual para estos
                + "WHERE id_consulta = ? AND estado = 'borrador'"; // Solo la consulta en curso
        try (Connection con = Conexion.obtener(); // Toma una conexión del pool
             PreparedStatement ps = con.prepareStatement(sql)) { // Prepara la consulta
            ps.setString(1, sintomas); // Síntomas
            ps.setString(2, signos); // Signos vitales
            ps.setString(3, antecedentes); // Antecedentes
            ps.setString(4, observaciones); // Observaciones
            ps.setInt(5, idConsulta); // Id de la consulta
            ps.executeUpdate(); // Ejecuta el UPDATE
        }
    }

    /** Agrega una indicación a la consulta en curso (es el push de la pila de deshacer). */
    public static void agregarAccion(int idConsulta, AccionClinica a) throws SQLException { // Guarda una indicación
        try (Connection con = Conexion.obtener()) { // Toma una conexión del pool
            insertarAccion(con, idConsulta, a); // La inserta y le pone su id
        }
    }

    /** Borra la última indicación de la consulta en curso (es el pop de la pila de deshacer). */
    public static void eliminarUltimaAccion(int idConsulta) throws SQLException { // Deshace la última indicación
        String sql = "DELETE FROM acciones_clinicas WHERE id_consulta = ? ORDER BY id_accion DESC LIMIT 1"; // La de id más alto es la última
        try (Connection con = Conexion.obtener(); // Toma una conexión del pool
             PreparedStatement ps = con.prepareStatement(sql)) { // Prepara la consulta
            ps.setInt(1, idConsulta); // Id de la consulta
            ps.executeUpdate(); // Ejecuta el DELETE
        }
    }

    /**
     * Cierra la consulta, marca al paciente como atendido y, si hay medicamentos, crea la receta.
     * Todo en una transacción. Devuelve null si salió bien, o el mensaje de error.
     */
    public static String finalizar(Consulta c, Paciente p, AccionClinica pendiente, boolean conReceta) throws SQLException { // Finaliza la consulta
        try (Connection con = Conexion.obtener()) { // Toma una conexión del pool
            con.setAutoCommit(false); // Inicia una transacción: o se hace todo o nada
            try { // Intenta todos los cambios
                if (pendiente != null) insertarAccion(con, c.getId(), pendiente); // Guarda la indicación que quedó escrita sin agregar
                LocalDateTime fin = LocalDateTime.now(); // Hora de cierre
                try (PreparedStatement ps = con.prepareStatement( // Cierra la consulta
                        "UPDATE consultas SET sintomas = ?, signos_vitales = ?, antecedentes = ?, observaciones = ?, " // Datos clínicos finales
                                + "estado = 'finalizada', hora_fin = ? WHERE id_consulta = ? AND estado = 'borrador'")) { // Solo si sigue en curso
                    ps.setString(1, c.getSintomas()); // Síntomas
                    ps.setString(2, c.getSignosVitales()); // Signos vitales
                    ps.setString(3, c.getAntecedentes()); // Antecedentes
                    ps.setString(4, c.getObservaciones()); // Observaciones
                    ps.setObject(5, fin); // Hora de fin
                    ps.setInt(6, c.getId()); // Id de la consulta
                    if (ps.executeUpdate() != 1) { // Si otra computadora ya la finalizó
                        con.rollback(); // Deshace la transacción
                        return "Esta consulta ya fue finalizada. Actualiza la página."; // Avisa
                    }
                }
                try (PreparedStatement ps = con.prepareStatement( // Marca al paciente como atendido
                        "UPDATE pacientes SET estado = 'atendido' WHERE id_paciente = ?")) { // Sale del consultorio
                    ps.setInt(1, p.getId()); // Id del paciente
                    ps.executeUpdate(); // Ejecuta el UPDATE
                }
                if (conReceta) { // Si recetó medicamentos
                    try (PreparedStatement ps = con.prepareStatement( // Crea la receta para farmacia
                            "INSERT INTO recetas (id_consulta, id_paciente, consultorio, hora_emision) VALUES (?, ?, ?, ?)")) { // Nace pendiente
                        ps.setInt(1, c.getId()); // Consulta de origen (sus medicamentos son los de la receta)
                        ps.setInt(2, p.getId()); // Paciente
                        ps.setString(3, p.getConsultorio() != null ? p.getConsultorio() : "Consultorio 02"); // Consultorio (o el de siempre)
                        ps.setObject(4, fin); // Hora de emisión
                        ps.executeUpdate(); // Ejecuta el INSERT
                    }
                }
                con.commit(); // Guarda todos los cambios
                c.setHoraFin(fin); // Actualiza también el objeto
                return null; // Sin error
            } catch (SQLException e) { // Si algo falló
                con.rollback(); // Deshace todo
                throw e; // Lo pasa a quien llamó
            } finally { // Siempre
                con.setAutoCommit(true); // Regresa la conexión a su modo normal antes de devolverla al pool
            }
        }
    }

    /** Consultas finalizadas hoy que siguen en el historial, de la más antigua a la más reciente. */
    public static List<Consulta> listarHistorialDelDia() throws SQLException { // Devuelve el historial del día
        String sql = "SELECT " + COLUMNAS + " FROM consultas c JOIN pacientes p ON p.id_paciente = c.id_paciente " // Consulta + paciente
                + "WHERE c.estado = 'finalizada' AND c.en_historial = 1 AND c.hora_fin >= ? " // Finalizadas hoy y no retiradas
                + "ORDER BY c.hora_fin, c.id_consulta"; // En el orden en que se terminaron
        List<Consulta> lista = new ArrayList<>(); // Lista donde se guardan
        try (Connection con = Conexion.obtener(); // Toma una conexión del pool
             PreparedStatement ps = con.prepareStatement(sql)) { // Prepara la consulta
            ps.setObject(1, LocalDate.now().atStartOfDay()); // Desde las 00:00 de hoy
            List<Integer> ids = new ArrayList<>(); // Ids para buscar sus indicaciones
            try (ResultSet rs = ps.executeQuery()) { // La ejecuta
                while (rs.next()) { // Recorre cada fila
                    Consulta c = leer(rs); // Arma la consulta
                    lista.add(c); // La guarda
                    ids.add(c.getId()); // Guarda su id
                }
            }
            Map<Integer, Lista<AccionClinica>> acciones = accionesDe(con, ids, false); // Indicaciones de todas en una sola consulta
            for (Consulta c : lista) { // Recorre las consultas
                Lista<AccionClinica> suyas = acciones.get(c.getId()); // Sus indicaciones
                if (suyas != null) c.setAcciones(suyas); // Las pone en la consulta
            }
        }
        return lista; // Devuelve el historial
    }

    /** Saca una consulta de la pila del historial (no se borra: queda guardada en la BD). */
    public static void retirarDelHistorial(int idConsulta) throws SQLException { // Pop del historial
        try (Connection con = Conexion.obtener(); // Toma una conexión del pool
             PreparedStatement ps = con.prepareStatement("UPDATE consultas SET en_historial = 0 WHERE id_consulta = ?")) { // La marca como retirada
            ps.setInt(1, idConsulta); // Id de la consulta
            ps.executeUpdate(); // Ejecuta el UPDATE
        }
    }

    /** Cuántas consultas se finalizaron hoy. */
    public static int contarAtendidosHoy() throws SQLException { // Pacientes atendidos en el día
        try (Connection con = Conexion.obtener(); // Toma una conexión del pool
             PreparedStatement ps = con.prepareStatement( // Cuenta las consultas
                     "SELECT COUNT(*) FROM consultas WHERE estado = 'finalizada' AND hora_fin >= ?")) { // Finalizadas desde las 00:00
            ps.setObject(1, LocalDate.now().atStartOfDay()); // Inicio del día
            try (ResultSet rs = ps.executeQuery()) { // La ejecuta
                return rs.next() ? rs.getInt(1) : 0; // Devuelve el total
            }
        }
    }

    /** Inserta una indicación y le pone el id generado. */
    private static void insertarAccion(Connection con, int idConsulta, AccionClinica a) throws SQLException { // Guarda una indicación
        String sql = "INSERT INTO acciones_clinicas (id_consulta, tipo, descripcion, dosis, frecuencia, cantidad, hora) " // Columnas a llenar
                + "VALUES (?, ?, ?, ?, ?, ?, ?)"; // Valores como parámetros
        try (PreparedStatement ps = con.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) { // Pide el id generado
            ps.setInt(1, idConsulta); // Consulta a la que pertenece
            ps.setString(2, a.getTipo()); // diagnostico | estudio | medicamento
            ps.setString(3, a.getDescripcion()); // Texto o nombre del medicamento
            ps.setString(4, a.getDosis() != null ? a.getDosis() : ""); // Dosis (vacía si no aplica)
            ps.setString(5, a.getFrecuencia() != null ? a.getFrecuencia() : ""); // Frecuencia (vacía si no aplica)
            ps.setInt(6, Math.max(0, a.getCantidad())); // Cantidad
            ps.setObject(7, a.getHora() != null ? a.getHora() : LocalDateTime.now()); // Hora de registro
            ps.executeUpdate(); // Ejecuta el INSERT
            try (ResultSet llaves = ps.getGeneratedKeys()) { // Lee el id generado
                if (llaves.next()) a.setId(llaves.getInt(1)); // Lo pone en el objeto
            }
        }
    }

    /**
     * Indicaciones de varias consultas en una sola consulta SQL, agrupadas por id de consulta
     * y en el orden en que se registraron. Con soloMedicamentos = true sirve para las recetas.
     */
    static Map<Integer, Lista<AccionClinica>> accionesDe(Connection con, List<Integer> ids, boolean soloMedicamentos) throws SQLException { // Busca indicaciones
        Map<Integer, Lista<AccionClinica>> mapa = new HashMap<>(); // id de consulta -> sus indicaciones
        if (ids.isEmpty()) return mapa; // Sin consultas no hay nada que buscar
        StringBuilder sql = new StringBuilder("SELECT id_accion, id_consulta, tipo, descripcion, dosis, frecuencia, cantidad, hora " // Columnas
                + "FROM acciones_clinicas WHERE id_consulta IN ("); // Filtra por las consultas pedidas
        for (int i = 0; i < ids.size(); i++) sql.append(i == 0 ? "?" : ", ?"); // Un ? por cada id
        sql.append(")"); // Cierra el IN
        if (soloMedicamentos) sql.append(" AND tipo = 'medicamento'"); // Solo medicamentos si es para recetas
        sql.append(" ORDER BY id_consulta, id_accion"); // En orden de registro
        try (PreparedStatement ps = con.prepareStatement(sql.toString())) { // Prepara la consulta
            for (int i = 0; i < ids.size(); i++) ps.setInt(i + 1, ids.get(i)); // Pone cada id
            try (ResultSet rs = ps.executeQuery()) { // La ejecuta
                while (rs.next()) { // Recorre cada fila
                    AccionClinica a = new AccionClinica(rs.getInt("id_accion"), rs.getString("tipo"), // Id y tipo
                            rs.getString("descripcion"), rs.getString("dosis"), // Descripción y dosis
                            rs.getString("frecuencia"), rs.getInt("cantidad")); // Frecuencia y cantidad
                    a.setHora(rs.getObject("hora", LocalDateTime.class)); // Hora real de registro
                    mapa.computeIfAbsent(rs.getInt("id_consulta"), k -> new Lista<>()).agregar(a); // La agrega a la lista de su consulta
                }
            }
        }
        return mapa; // Devuelve las indicaciones agrupadas
    }

    /** Convierte la fila actual (consulta + paciente) en una Consulta sin indicaciones. */
    private static Consulta leer(ResultSet rs) throws SQLException { // Arma una Consulta
        Consulta c = new Consulta(rs.getInt("id_consulta"), PacienteDao.leer(rs)); // Id y paciente
        c.setSintomas(rs.getString("sintomas")); // Síntomas
        c.setSignosVitales(rs.getString("signos_vitales")); // Signos vitales
        c.setAntecedentes(rs.getString("antecedentes")); // Antecedentes
        c.setObservaciones(rs.getString("observaciones")); // Observaciones
        c.setImpresionDiagnostica(rs.getString("impresion_diagnostica")); // Impresión diagnóstica
        c.setHoraInicio(rs.getObject("hora_inicio", LocalDateTime.class)); // Hora de inicio
        c.setHoraFin(rs.getObject("hora_fin", LocalDateTime.class)); // Hora de fin (null si sigue en curso)
        return c; // Devuelve la consulta
    }
}
