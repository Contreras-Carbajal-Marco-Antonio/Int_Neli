package mx.edu.utez.int_nelida.Adicionales;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

public class Paciente {
    private int id;
    private String nombre_o_curp;
    private int edad;
    private String genero;
    private String motivo;
    private int prioridad; // 1=Alta, 2=Media, 3=Baja
    private String alergias;
    private String consultorio;
    private LocalDateTime horaLlegada;

    public Paciente() {
        this.horaLlegada = LocalDateTime.now();
        this.alergias = "No referidas";
    }

    public Paciente(int id, String nombre_o_curp, int edad, String genero, String motivo, int prioridad) {
        this.id = id;
        this.nombre_o_curp = nombre_o_curp;
        this.edad = edad;
        this.genero = genero;
        this.motivo = motivo;
        this.prioridad = prioridad;
        this.alergias = "No referidas";
        this.horaLlegada = LocalDateTime.now();
    }

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public String getNombre_o_curp() {
        return nombre_o_curp;
    }

    public void setNombre_o_curp(String nombre_o_curp) {
        this.nombre_o_curp = nombre_o_curp;
    }

    public int getEdad() {
        return edad;
    }

    public void setEdad(int edad) {
        this.edad = edad;
    }

    public String getGenero() {
        return genero;
    }

    public void setGenero(String genero) {
        this.genero = genero;
    }

    public String getMotivo() {
        return motivo;
    }

    public void setMotivo(String motivo) {
        this.motivo = motivo;
    }

    public int getPrioridad() {
        return prioridad;
    }

    public void setPrioridad(int prioridad) {
        this.prioridad = prioridad;
    }

    public String getAlergias() {
        return alergias;
    }

    public void setAlergias(String alergias) {
        this.alergias = alergias;
    }

    public String getConsultorio() {
        return consultorio;
    }

    public void setConsultorio(String consultorio) {
        this.consultorio = consultorio;
    }

    public LocalDateTime getHoraLlegada() {
        return horaLlegada;
    }

    public void setHoraLlegada(LocalDateTime horaLlegada) {
        this.horaLlegada = horaLlegada;
    }

    public String getPrioridadTexto() {
        if (prioridad == 1) return "Alta";
        if (prioridad == 2) return "Media";
        return "Baja";
    }

    public String getPrioridadClase() {
        if (prioridad == 1) return "alta";
        if (prioridad == 2) return "media";
        return "baja";
    }

    public String getHoraLlegadaTexto() {
        if (horaLlegada == null) return "--:--";
        return horaLlegada.format(DateTimeFormatter.ofPattern("HH:mm"));
    }

    public long getMinutosEspera() {
        if (horaLlegada == null) return 0;
        return java.time.Duration.between(horaLlegada, LocalDateTime.now()).toMinutes();
    }

    public String getIniciales() {
        if (nombre_o_curp == null || nombre_o_curp.isEmpty()) return "??";
        String[] partes = nombre_o_curp.trim().split("\\s+");
        if (partes.length == 1) {
            String p = partes[0];
            return p.length() >= 2 ? p.substring(0, 2).toUpperCase() : p.toUpperCase();
        }
        return ("" + partes[0].charAt(0) + partes[partes.length - 1].charAt(0)).toUpperCase();
    }

    @Override
    public String toString() {
        return id + " - " + nombre_o_curp + " [" + getPrioridadTexto() + "]";
    }
}
