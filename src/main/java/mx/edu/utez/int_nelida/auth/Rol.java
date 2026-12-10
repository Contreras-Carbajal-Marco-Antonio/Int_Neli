package mx.edu.utez.int_nelida.auth; // Paquete de las clases de inicio de sesión

import java.io.Serializable; // Permite guardar el objeto en la sesión

/** Un registro de la tabla roles (sin el hash de la contraseña). */
public class Rol implements Serializable { // Representa un rol de la tabla roles

    private static final long serialVersionUID = 1L; // Versión de la clase para la serialización

    private final int id; // Id del rol en la BD
    private final String nombre; // Nombre del rol (doctor, farmacia, recepcionista)
    private final String descripcion; // Descripción que se muestra en el login

    public Rol(int id, String nombre, String descripcion) { // Constructor que recibe los datos del rol
        this.id = id; // Guarda el id
        this.nombre = nombre; // Guarda el nombre
        this.descripcion = descripcion; // Guarda la descripción
    }

    public int getId() { return id; } // Devuelve el id
    public String getNombre() { return nombre; } // Devuelve el nombre
    public String getDescripcion() { return descripcion; } // Devuelve la descripción

    /** Nombre para mostrar en pantalla: "doctor" -> "Doctor". */
    public String getEtiqueta() { // Devuelve el nombre con la primera letra en mayúscula
        if (nombre == null || nombre.isEmpty()) return ""; // Si no hay nombre regresa texto vacío
        return Character.toUpperCase(nombre.charAt(0)) + nombre.substring(1); // Primera letra en mayúscula más el resto del nombre
    }
}
