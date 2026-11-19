package mx.edu.utez.int_nelida.Adicionales;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

public class Consulta {
    private int id;
    private Paciente paciente;
    private String sintomas;
    private String impresionDiagnostica;
    private String antecedentes;
    private String observaciones;
    private String signosVitales;
    private Lista<AccionClinica> acciones;
    private LocalDateTime horaInicio;
    private LocalDateTime horaFin;

    public Consulta() {
        this.acciones = new Lista<>();
        this.horaInicio = LocalDateTime.now();
    }

    public Consulta(int id, Paciente paciente) {
        this.id = id;
        this.paciente = paciente;
        this.acciones = new Lista<>();
        this.horaInicio = LocalDateTime.now();
    }

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public Paciente getPaciente() {
        return paciente;
    }

    public void setPaciente(Paciente paciente) {
        this.paciente = paciente;
    }

    public String getSintomas() {
        return sintomas;
    }

    public void setSintomas(String sintomas) {
        this.sintomas = sintomas;
    }

    public String getImpresionDiagnostica() {
        return impresionDiagnostica;
    }

    public void setImpresionDiagnostica(String impresionDiagnostica) {
        this.impresionDiagnostica = impresionDiagnostica;
    }

    public String getAntecedentes() {
        return antecedentes;
    }

    public void setAntecedentes(String antecedentes) {
        this.antecedentes = antecedentes;
    }

    public String getObservaciones() {
        return observaciones;
    }

    public void setObservaciones(String observaciones) {
        this.observaciones = observaciones;
    }

    public String getSignosVitales() {
        return signosVitales;
    }

    public void setSignosVitales(String signosVitales) {
        this.signosVitales = signosVitales;
    }

    public Lista<AccionClinica> getAcciones() {
        return acciones;
    }

    public void setAcciones(Lista<AccionClinica> acciones) {
        this.acciones = acciones;
    }

    public LocalDateTime getHoraInicio() {
        return horaInicio;
    }

    public void setHoraInicio(LocalDateTime horaInicio) {
        this.horaInicio = horaInicio;
    }

    public LocalDateTime getHoraFin() {
        return horaFin;
    }

    public void setHoraFin(LocalDateTime horaFin) {
        this.horaFin = horaFin;
    }

    public String getHoraFinTexto() {
        if (horaFin == null) return "--:--";
        return horaFin.format(DateTimeFormatter.ofPattern("HH:mm"));
    }

    public String getResumen() {
        String nombre = paciente != null ? paciente.getNombre_o_curp() : "Sin paciente";
        return "Consulta #" + id + " · " + nombre + " · " + getHoraFinTexto();
    }

    @Override
    public String toString() {
        return getResumen();
    }
}
