package mx.edu.utez.int_nelida.Adicionales;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

public class Receta {
    private String folio;
    private int pacienteId;
    private String pacienteNombre;
    private int pacienteEdad;
    private String consultorio;
    private String estado; // pendiente | despachada
    private LocalDateTime horaEmision;
    private Lista<AccionClinica> items;

    public Receta() {
        this.estado = "pendiente";
        this.horaEmision = LocalDateTime.now();
        this.items = new Lista<>();
    }

    public Receta(String folio, Paciente paciente, Lista<AccionClinica> items) {
        this.folio = folio;
        this.pacienteId = paciente.getId();
        this.pacienteNombre = paciente.getNombre_o_curp();
        this.pacienteEdad = paciente.getEdad();
        this.consultorio = paciente.getConsultorio() != null ? paciente.getConsultorio() : "Consultorio 02";
        this.estado = "pendiente";
        this.horaEmision = LocalDateTime.now();
        this.items = items != null ? items : new Lista<>();
    }

    public String getFolio() {
        return folio;
    }

    public void setFolio(String folio) {
        this.folio = folio;
    }

    public int getPacienteId() {
        return pacienteId;
    }

    public void setPacienteId(int pacienteId) {
        this.pacienteId = pacienteId;
    }

    public String getPacienteNombre() {
        return pacienteNombre;
    }

    public void setPacienteNombre(String pacienteNombre) {
        this.pacienteNombre = pacienteNombre;
    }

    public int getPacienteEdad() {
        return pacienteEdad;
    }

    public void setPacienteEdad(int pacienteEdad) {
        this.pacienteEdad = pacienteEdad;
    }

    public String getConsultorio() {
        return consultorio;
    }

    public void setConsultorio(String consultorio) {
        this.consultorio = consultorio;
    }

    public String getEstado() {
        return estado;
    }

    public void setEstado(String estado) {
        this.estado = estado;
    }

    public LocalDateTime getHoraEmision() {
        return horaEmision;
    }

    public void setHoraEmision(LocalDateTime horaEmision) {
        this.horaEmision = horaEmision;
    }

    public Lista<AccionClinica> getItems() {
        return items;
    }

    public void setItems(Lista<AccionClinica> items) {
        this.items = items;
    }

    public String getHoraEmisionTexto() {
        if (horaEmision == null) return "--:--";
        return horaEmision.format(DateTimeFormatter.ofPattern("HH:mm"));
    }

    public long getMinutosEspera() {
        if (horaEmision == null) return 0;
        return java.time.Duration.between(horaEmision, LocalDateTime.now()).toMinutes();
    }

    public String getIniciales() {
        if (pacienteNombre == null || pacienteNombre.isEmpty()) return "??";
        String[] partes = pacienteNombre.trim().split("\\s+");
        if (partes.length == 1) {
            String p = partes[0];
            return p.length() >= 2 ? p.substring(0, 2).toUpperCase() : p.toUpperCase();
        }
        return ("" + partes[0].charAt(0) + partes[partes.length - 1].charAt(0)).toUpperCase();
    }

    @Override
    public String toString() {
        return folio + " - " + pacienteNombre + " [" + estado + "]";
    }
}
