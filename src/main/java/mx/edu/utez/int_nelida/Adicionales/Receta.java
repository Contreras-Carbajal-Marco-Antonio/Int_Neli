package mx.edu.utez.int_nelida.Adicionales; // Paquete de modelos y estructuras auxiliares

import java.time.LocalDateTime; // Clase para manejar fecha y hora
import java.time.format.DateTimeFormatter; // Clase para dar formato a fechas/horas

public class Receta { // Representa una receta enviada a farmacia
    private int id; // Id de la receta en la base de datos (el folio es "RX-" + id)
    private int idConsulta; // Consulta que generó la receta (sus medicamentos vienen de ahí)
    private String folio; // Folio único de la receta
    private int pacienteId; // Id del paciente
    private String pacienteNombre; // Nombre del paciente
    private int pacienteEdad; // Edad del paciente
    private String consultorio; // Consultorio que emitió la receta
    private String estado; // Estado de la receta: pendiente | despachada
    private LocalDateTime horaEmision; // Hora en que se emitió
    private Lista<AccionClinica> items; // Medicamentos incluidos en la receta

    public Receta() { // Constructor vacío
        this.estado = "pendiente"; // Toda receta inicia pendiente
        this.horaEmision = LocalDateTime.now(); // Registra la hora actual
        this.items = new Lista<>(); // Inicia la lista de medicamentos vacía
    }

    public Receta(String folio, Paciente paciente, Lista<AccionClinica> items) { // Constructor a partir de un paciente y sus medicamentos
        this.folio = folio; // Asigna el folio
        this.pacienteId = paciente.getId(); // Copia el id del paciente
        this.pacienteNombre = paciente.getNombre_o_curp(); // Copia el nombre del paciente
        this.pacienteEdad = paciente.getEdad(); // Copia la edad del paciente
        this.consultorio = paciente.getConsultorio() != null ? paciente.getConsultorio() : "Consultorio 02"; // Usa su consultorio o uno por defecto
        this.estado = "pendiente"; // Toda receta inicia pendiente
        this.horaEmision = LocalDateTime.now(); // Registra la hora actual
        this.items = items != null ? items : new Lista<>(); // Usa los items recibidos o una lista vacía
    }

    public int getId() { // Obtiene el id en la base de datos
        return id; // Regresa el id
    }

    public void setId(int id) { // Cambia el id
        this.id = id; // Asigna el nuevo id
    }

    public int getIdConsulta() { // Obtiene la consulta de origen
        return idConsulta; // Regresa el id de la consulta
    }

    public void setIdConsulta(int idConsulta) { // Cambia la consulta de origen
        this.idConsulta = idConsulta; // Asigna el nuevo id
    }

    public String getFolio() { // Obtiene el folio
        return folio; // Regresa el folio
    }

    public void setFolio(String folio) { // Cambia el folio
        this.folio = folio; // Asigna el nuevo folio
    }

    public int getPacienteId() { // Obtiene el id del paciente
        return pacienteId; // Regresa el id del paciente
    }

    public void setPacienteId(int pacienteId) { // Cambia el id del paciente
        this.pacienteId = pacienteId; // Asigna el nuevo id
    }

    public String getPacienteNombre() { // Obtiene el nombre del paciente
        return pacienteNombre; // Regresa el nombre
    }

    public void setPacienteNombre(String pacienteNombre) { // Cambia el nombre del paciente
        this.pacienteNombre = pacienteNombre; // Asigna el nuevo nombre
    }

    public int getPacienteEdad() { // Obtiene la edad del paciente
        return pacienteEdad; // Regresa la edad
    }

    public void setPacienteEdad(int pacienteEdad) { // Cambia la edad del paciente
        this.pacienteEdad = pacienteEdad; // Asigna la nueva edad
    }

    public String getConsultorio() { // Obtiene el consultorio
        return consultorio; // Regresa el consultorio
    }

    public void setConsultorio(String consultorio) { // Cambia el consultorio
        this.consultorio = consultorio; // Asigna el nuevo consultorio
    }

    public String getEstado() { // Obtiene el estado
        return estado; // Regresa el estado
    }

    public void setEstado(String estado) { // Cambia el estado
        this.estado = estado; // Asigna el nuevo estado
    }

    public LocalDateTime getHoraEmision() { // Obtiene la hora de emisión
        return horaEmision; // Regresa la hora de emisión
    }

    public void setHoraEmision(LocalDateTime horaEmision) { // Cambia la hora de emisión
        this.horaEmision = horaEmision; // Asigna la nueva hora
    }

    public Lista<AccionClinica> getItems() { // Obtiene los medicamentos de la receta
        return items; // Regresa la lista
    }

    public void setItems(Lista<AccionClinica> items) { // Cambia los medicamentos de la receta
        this.items = items; // Asigna la nueva lista
    }

    public String getHoraEmisionTexto() { // Devuelve la hora de emisión como texto HH:mm
        if (horaEmision == null) return "--:--"; // Si no hay hora, muestra guiones
        return horaEmision.format(DateTimeFormatter.ofPattern("HH:mm")); // Formatea la hora a HH:mm
    }

    public long getMinutosEspera() { // Minutos que lleva la receta esperando
        if (horaEmision == null) return 0; // Sin hora no hay espera
        return java.time.Duration.between(horaEmision, LocalDateTime.now()).toMinutes(); // Diferencia entre emisión y ahora
    }

    public String getIniciales() { // Obtiene las iniciales del paciente para el avatar
        if (pacienteNombre == null || pacienteNombre.isEmpty()) return "??"; // Sin nombre devuelve "??"
        String[] partes = pacienteNombre.trim().split("\\s+"); // Separa el nombre por espacios
        if (partes.length == 1) { // Si solo hay una palabra
            String p = partes[0]; // Toma esa palabra
            return p.length() >= 2 ? p.substring(0, 2).toUpperCase() : p.toUpperCase(); // Usa sus 2 primeras letras en mayúscula
        }
        return ("" + partes[0].charAt(0) + partes[partes.length - 1].charAt(0)).toUpperCase(); // Primera letra del primer y último nombre
    }

    @Override // Sobrescribe el método de Object
    public String toString() { // Representación en texto
        return folio + " - " + pacienteNombre + " [" + estado + "]"; // Ej. "RX-001 - Juan [pendiente]"
    }
}
