package mx.edu.utez.int_nelida.Adicionales; // Paquete de modelos y estructuras auxiliares

public class Medicamento { // Representa un medicamento del inventario de farmacia
    private int id; // Identificador del medicamento
    private String nombre; // Nombre del medicamento
    private int cantidad; // Unidades en existencia
    private String categoria; // Categoría (ej. analgésico, antibiótico)
    private String caducidad; // Fecha de caducidad en texto

    public Medicamento() {} // Constructor vacío

    public Medicamento(int id, String nombre, int cantidad, String categoria, String caducidad) { // Constructor con todos los datos
        this.id = id; // Asigna el id
        this.nombre = nombre; // Asigna el nombre
        this.cantidad = cantidad; // Asigna la cantidad
        this.categoria = categoria; // Asigna la categoría
        this.caducidad = caducidad; // Asigna la caducidad
    }

    public int getId() { // Obtiene el id
        return id; // Regresa el id
    }

    public void setId(int id) { // Cambia el id
        this.id = id; // Asigna el nuevo id
    }

    public String getNombre() { // Obtiene el nombre
        return nombre; // Regresa el nombre
    }

    public void setNombre(String nombre) { // Cambia el nombre
        this.nombre = nombre; // Asigna el nuevo nombre
    }

    public int getCantidad() { // Obtiene la cantidad
        return cantidad; // Regresa la cantidad
    }

    public void setCantidad(int cantidad) { // Cambia la cantidad
        this.cantidad = cantidad; // Asigna la nueva cantidad
    }

    public String getCategoria() { // Obtiene la categoría
        return categoria; // Regresa la categoría
    }

    public void setCategoria(String categoria) { // Cambia la categoría
        this.categoria = categoria; // Asigna la nueva categoría
    }

    public String getCaducidad() { // Obtiene la caducidad
        return caducidad; // Regresa la caducidad
    }

    public void setCaducidad(String caducidad) { // Cambia la caducidad
        this.caducidad = caducidad; // Asigna la nueva caducidad
    }

    public boolean esExistenciaBaja() { // Indica si quedan pocas unidades
        return cantidad <= 50; // Existencia baja si hay 50 o menos
    }

    @Override // Sobrescribe el método de Object
    public String toString() { // Representación en texto
        return id + " - " + nombre + " (" + cantidad + ")"; // Ej. "1 - Paracetamol (120)"
    }
}
