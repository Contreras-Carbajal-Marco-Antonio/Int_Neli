package mx.edu.utez.int_nelida.Adicionales; // Paquete de modelos y estructuras auxiliares

import java.time.LocalDateTime; // Clase para manejar fecha y hora
import java.time.format.DateTimeFormatter; // Clase para dar formato a fechas/horas

public class Paciente { // Representa a un paciente registrado en triage
    private int id; // Identificador del paciente
    private String nombre_o_curp; // Nombre completo o CURP
    private int edad; // Edad en años
    private String genero; // Género del paciente
    private String motivo; // Motivo de la visita
    private int prioridad; // Prioridad de triage: 1=Alta, 2=Media, 3=Baja
    private String alergias; // Alergias conocidas
    private String consultorio; // Consultorio asignado
    private LocalDateTime horaLlegada; // Hora en que llegó a triage

    public Paciente() { // Constructor vacío
        this.horaLlegada = LocalDateTime.now(); // Registra la hora de llegada actual
        this.alergias = "No referidas"; // Valor por defecto de alergias
    }

    public Paciente(int id, String nombre_o_curp, int edad, String genero, String motivo, int prioridad) { // Constructor con los datos principales
        this.id = id; // Asigna el id
        this.nombre_o_curp = nombre_o_curp; // Asigna nombre o CURP
        this.edad = edad; // Asigna la edad
        this.genero = genero; // Asigna el género
        this.motivo = motivo; // Asigna el motivo
        this.prioridad = prioridad; // Asigna la prioridad
        this.alergias = "No referidas"; // Valor por defecto de alergias
        this.horaLlegada = LocalDateTime.now(); // Registra la hora de llegada actual
    }

    public int getId() { // Obtiene el id
        return id; // Regresa el id
    }

    public void setId(int id) { // Cambia el id
        this.id = id; // Asigna el nuevo id
    }

    public String getNombre_o_curp() { // Obtiene nombre o CURP
        return nombre_o_curp; // Regresa nombre o CURP
    }

    public void setNombre_o_curp(String nombre_o_curp) { // Cambia nombre o CURP
        this.nombre_o_curp = nombre_o_curp; // Asigna el nuevo valor
    }

    public int getEdad() { // Obtiene la edad
        return edad; // Regresa la edad
    }

    public void setEdad(int edad) { // Cambia la edad
        this.edad = edad; // Asigna la nueva edad
    }

    public String getGenero() { // Obtiene el género
        return genero; // Regresa el género
    }

    public void setGenero(String genero) { // Cambia el género
        this.genero = genero; // Asigna el nuevo género
    }

    public String getMotivo() { // Obtiene el motivo
        return motivo; // Regresa el motivo
    }

    public void setMotivo(String motivo) { // Cambia el motivo
        this.motivo = motivo; // Asigna el nuevo motivo
    }

    public int getPrioridad() { // Obtiene la prioridad
        return prioridad; // Regresa la prioridad
    }

    public void setPrioridad(int prioridad) { // Cambia la prioridad
        this.prioridad = prioridad; // Asigna la nueva prioridad
    }

    public String getAlergias() { // Obtiene las alergias
        return alergias; // Regresa las alergias
    }

    public void setAlergias(String alergias) { // Cambia las alergias
        this.alergias = alergias; // Asigna las nuevas alergias
    }

    public String getConsultorio() { // Obtiene el consultorio asignado
        return consultorio; // Regresa el consultorio
    }

    public void setConsultorio(String consultorio) { // Cambia el consultorio asignado
        this.consultorio = consultorio; // Asigna el nuevo consultorio
    }

    public LocalDateTime getHoraLlegada() { // Obtiene la hora de llegada
        return horaLlegada; // Regresa la hora de llegada
    }

    public void setHoraLlegada(LocalDateTime horaLlegada) { // Cambia la hora de llegada
        this.horaLlegada = horaLlegada; // Asigna la nueva hora
    }

    public String getPrioridadTexto() { // Devuelve la prioridad como palabra
        if (prioridad == 1) return "Alta"; // 1 = Alta
        if (prioridad == 2) return "Media"; // 2 = Media
        return "Baja"; // Cualquier otro valor = Baja
    }

    public String getPrioridadClase() { // Devuelve el nombre de clase CSS según la prioridad
        if (prioridad == 1) return "alta"; // Clase para prioridad alta
        if (prioridad == 2) return "media"; // Clase para prioridad media
        return "baja"; // Clase para prioridad baja
    }

    public String getHoraLlegadaTexto() { // Devuelve la hora de llegada como texto HH:mm
        if (horaLlegada == null) return "--:--"; // Si no hay hora, muestra guiones
        return horaLlegada.format(DateTimeFormatter.ofPattern("HH:mm")); // Formatea la hora a HH:mm
    }

    public long getMinutosEspera() { // Calcula cuántos minutos lleva esperando
        if (horaLlegada == null) return 0; // Sin hora de llegada no hay espera
        return java.time.Duration.between(horaLlegada, LocalDateTime.now()).toMinutes(); // Diferencia entre llegada y ahora
    }

    public String getIniciales() { // Obtiene las iniciales para el avatar
        if (nombre_o_curp == null || nombre_o_curp.isEmpty()) return "??"; // Sin nombre devuelve "??"
        String[] partes = nombre_o_curp.trim().split("\\s+"); // Separa el nombre por espacios
        if (partes.length == 1) { // Si solo hay una palabra
            String p = partes[0]; // Toma esa palabra
            return p.length() >= 2 ? p.substring(0, 2).toUpperCase() : p.toUpperCase(); // Usa sus 2 primeras letras en mayúscula
        }
        return ("" + partes[0].charAt(0) + partes[partes.length - 1].charAt(0)).toUpperCase(); // Primera letra del primer y último nombre
    }

    @Override // Sobrescribe el método de Object
    public String toString() { // Representación en texto
        return id + " - " + nombre_o_curp + " [" + getPrioridadTexto() + "]"; // Ej. "1 - Juan [Alta]"
    }
}
