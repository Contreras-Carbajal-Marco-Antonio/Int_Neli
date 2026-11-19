package mx.edu.utez.int_nelida.Adicionales;

public class Medicamento {
    private int id;
    private String nombre;
    private int cantidad;
    private String categoria;
    private String caducidad;

    public Medicamento() {}

    public Medicamento(int id, String nombre, int cantidad, String categoria, String caducidad) {
        this.id = id;
        this.nombre = nombre;
        this.cantidad = cantidad;
        this.categoria = categoria;
        this.caducidad = caducidad;
    }

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public String getNombre() {
        return nombre;
    }

    public void setNombre(String nombre) {
        this.nombre = nombre;
    }

    public int getCantidad() {
        return cantidad;
    }

    public void setCantidad(int cantidad) {
        this.cantidad = cantidad;
    }

    public String getCategoria() {
        return categoria;
    }

    public void setCategoria(String categoria) {
        this.categoria = categoria;
    }

    public String getCaducidad() {
        return caducidad;
    }

    public void setCaducidad(String caducidad) {
        this.caducidad = caducidad;
    }

    public boolean esExistenciaBaja() {
        return cantidad <= 50;
    }

    @Override
    public String toString() {
        return id + " - " + nombre + " (" + cantidad + ")";
    }
}
