package mx.edu.utez.int_nelida.Adicionales;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

public class AccionClinica {
    private int id;
    private String tipo; // diagnostico | estudio | medicamento
    private String descripcion;
    private String dosis;
    private String frecuencia;
    private int cantidad;
    private LocalDateTime hora;

    public AccionClinica() {
        this.hora = LocalDateTime.now();
    }

    public AccionClinica(int id, String tipo, String descripcion, String dosis, String frecuencia, int cantidad) {
        this.id = id;
        this.tipo = tipo;
        this.descripcion = descripcion;
        this.dosis = dosis;
        this.frecuencia = frecuencia;
        this.cantidad = cantidad;
        this.hora = LocalDateTime.now();
    }

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public String getTipo() {
        return tipo;
    }

    public void setTipo(String tipo) {
        this.tipo = tipo;
    }

    public String getDescripcion() {
        return descripcion;
    }

    public void setDescripcion(String descripcion) {
        this.descripcion = descripcion;
    }

    public String getDosis() {
        return dosis;
    }

    public void setDosis(String dosis) {
        this.dosis = dosis;
    }

    public String getFrecuencia() {
        return frecuencia;
    }

    public void setFrecuencia(String frecuencia) {
        this.frecuencia = frecuencia;
    }

    public int getCantidad() {
        return cantidad;
    }

    public void setCantidad(int cantidad) {
        this.cantidad = cantidad;
    }

    public LocalDateTime getHora() {
        return hora;
    }

    public void setHora(LocalDateTime hora) {
        this.hora = hora;
    }

    public String getHoraTexto() {
        if (hora == null) return "--:--";
        return hora.format(DateTimeFormatter.ofPattern("HH:mm"));
    }

    public boolean esMedicamento() {
        return "medicamento".equalsIgnoreCase(tipo);
    }

    @Override
    public String toString() {
        return tipo + ": " + descripcion;
    }
}
