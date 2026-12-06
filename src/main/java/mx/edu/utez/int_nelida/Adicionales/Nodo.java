package mx.edu.utez.int_nelida.Adicionales; // Paquete de estructuras de datos auxiliares

public class Nodo<T> { // Nodo genérico usado por listas, pilas y colas enlazadas
    T valor; // Dato que guarda el nodo
    Nodo<T> siguiente; // Referencia al siguiente nodo de la cadena

    public Nodo(T valor) { // Constructor: crea un nodo con el valor dado
        this.valor = valor; // Asigna el dato recibido
        siguiente = null; // Al crearse aún no apunta a ningún otro nodo
    }
}
