package mx.edu.utez.int_nelida.Adicionales; // Paquete de modelos y estructuras auxiliares

import java.time.LocalDateTime; // Clase para manejar fecha y hora
import java.time.format.DateTimeFormatter; // Clase para dar formato a fechas/horas

public class AccionClinica { // Representa una acción registrada en una consulta médica
    private int id; // Identificador de la acción
    private String tipo; // Tipo de acción: diagnostico | estudio | medicamento
    private String descripcion; // Descripción de la acción (ej. nombre del medicamento)
    private String dosis; // Dosis indicada (solo medicamentos)
    private String frecuencia; // Cada cuánto se aplica (solo medicamentos)
    private int cantidad; // Cantidad de unidades a surtir
    private LocalDateTime hora; // Momento en que se registró la acción

    public AccionClinica() { // Constructor vacío
        this.hora = LocalDateTime.now(); // Registra la hora actual
    }

    public AccionClinica(int id, String tipo, String descripcion, String dosis, String frecuencia, int cantidad) { // Constructor con todos los datos
        this.id = id; // Asigna el id
        this.tipo = tipo; // Asigna el tipo
        this.descripcion = descripcion; // Asigna la descripción
        this.dosis = dosis; // Asigna la dosis
        this.frecuencia = frecuencia; // Asigna la frecuencia
        this.cantidad = cantidad; // Asigna la cantidad
        this.hora = LocalDateTime.now(); // Registra la hora actual
    }

    public int getId() { // Obtiene el id
        return id; // Regresa el id
    }

    public void setId(int id) { // Cambia el id
        this.id = id; // Asigna el nuevo id
    }

    public String getTipo() { // Obtiene el tipo
        return tipo; // Regresa el tipo
    }

    public void setTipo(String tipo) { // Cambia el tipo
        this.tipo = tipo; // Asigna el nuevo tipo
    }

    public String getDescripcion() { // Obtiene la descripción
        return descripcion; // Regresa la descripción
    }

    public void setDescripcion(String descripcion) { // Cambia la descripción
        this.descripcion = descripcion; // Asigna la nueva descripción
    }

    public String getDosis() { // Obtiene la dosis
        return dosis; // Regresa la dosis
    }

    public void setDosis(String dosis) { // Cambia la dosis
        this.dosis = dosis; // Asigna la nueva dosis
    }

    public String getFrecuencia() { // Obtiene la frecuencia
        return frecuencia; // Regresa la frecuencia
    }

    public void setFrecuencia(String frecuencia) { // Cambia la frecuencia
        this.frecuencia = frecuencia; // Asigna la nueva frecuencia
    }

    public int getCantidad() { // Obtiene la cantidad
        return cantidad; // Regresa la cantidad
    }

    public void setCantidad(int cantidad) { // Cambia la cantidad
        this.cantidad = cantidad; // Asigna la nueva cantidad
    }

    public LocalDateTime getHora() { // Obtiene la hora de registro
        return hora; // Regresa la hora
    }

    public void setHora(LocalDateTime hora) { // Cambia la hora de registro
        this.hora = hora; // Asigna la nueva hora
    }

    public String getHoraTexto() { // Devuelve la hora como texto HH:mm
        if (hora == null) return "--:--"; // Si no hay hora, muestra guiones
        return hora.format(DateTimeFormatter.ofPattern("HH:mm")); // Formatea la hora a HH:mm
    }

    public boolean esMedicamento() { // Indica si la acción es un medicamento
        return "medicamento".equalsIgnoreCase(tipo); // Compara el tipo sin importar mayúsculas
    }

    @Override // Sobrescribe el método de Object
    public String toString() { // Representación en texto
        return tipo + ": " + descripcion; // Ej. "medicamento: Paracetamol"
    }
}
